package com.benchpress.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.benchpress.TestcontainersConfiguration;
import com.benchpress.ops.LoadRunRepository;
import com.benchpress.ops.RunReportTest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {"benchpress.admin.username=admin", "benchpress.admin.password=test"})
@AutoConfigureMockMvc
class AdminSecurityTest {

    static final String RUN = "{\"meta\": " + RunReportTest.META + ", \"summary\": " + RunReportTest.SUMMARY
            + ", \"k6ExitCode\": 99}";

    @Autowired
    MockMvc mvc;
    @Autowired
    LoadRunRepository repository;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM ops.load_run");
    }

    @Test
    void 비로그인_사용자는_콘솔_대신_로그인_화면으로() throws Exception {
        for (String path : new String[]{"/admin", "/admin/runs", "/admin/runs/compare?a=1&b=2", "/admin/playground"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        }
    }

    @Test
    void 자격_증명_없이_기록_API를_호출하면_401() throws Exception {
        mvc.perform(post("/admin/api/runs").contentType(MediaType.APPLICATION_JSON).content(RUN))
                .andExpect(status().isUnauthorized());
        assertThat(repository.count()).isZero();
    }

    @Test
    void 잘못된_비밀번호는_401() throws Exception {
        mvc.perform(post("/admin/api/runs").with(httpBasic("admin", "wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(RUN))
                .andExpect(status().isUnauthorized());
        assertThat(repository.count()).isZero();
    }

    @Test
    void 폼_로그인_세션_쿠키로는_기록_API를_호출할_수_없다() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("admin").password("test"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getRequest().getSession(false);
        mvc.perform(get("/admin").session(session)).andExpect(status().isOk());

        mvc.perform(post("/admin/api/runs").session(session).contentType(MediaType.APPLICATION_JSON).content(RUN))
                .andExpect(status().isUnauthorized());
        assertThat(repository.count()).isZero();
    }

    @Test
    void 관리자_자격_증명이면_저장되고_재전송은_중복_저장하지_않는다() throws Exception {
        mvc.perform(post("/admin/api/runs").with(httpBasic("admin", "test"))
                        .contentType(MediaType.APPLICATION_JSON).content(RUN))
                .andExpect(status().isCreated());
        mvc.perform(post("/admin/api/runs").with(httpBasic("admin", "test"))
                        .contentType(MediaType.APPLICATION_JSON).content(RUN))
                .andExpect(status().isOk());

        assertThat(repository.findAll()).singleElement().satisfies(run -> {
            assertThat(run.getVariant()).isEqualTo("v1-naive");
            assertThat(run.getP95Ms()).isEqualTo(180.5);
            assertThat(run.getIntegrityResult()).isEqualTo("위반 37건");
        });
        Long id = repository.findAll().getFirst().getId();
        mvc.perform(get("/admin/runs").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("위반 37건")))
                .andExpect(content().string(containsString("최근 100건")));
        mvc.perform(get("/admin/runs/compare").param("a", id.toString()).param("b", id.toString())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("20261207-120000-coupon-issue-v1-naive")));
    }

    @Test
    void 같은_기록을_동시에_보내도_하나만_저장되고_모두_성공한다() throws Exception {
        int requests = 8;
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> send = () -> {
            start.await();
            return mvc.perform(post("/admin/api/runs").with(httpBasic("admin", "test"))
                            .contentType(MediaType.APPLICATION_JSON).content(RUN))
                    .andReturn().getResponse().getStatus();
        };
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> results = Stream.generate(() -> pool.submit(send))
                    .limit(requests).toList();
            start.countDown();
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
        }
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 200).hasSize(requests - 1);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void 형식이_틀린_기록은_400() throws Exception {
        mvc.perform(post("/admin/api/runs").with(httpBasic("admin", "test"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"meta\": {}, \"summary\": {}, \"k6ExitCode\": 0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 기능_체험_화면에_등록된_variant가_보인다() throws Exception {
        mvc.perform(get("/admin/playground").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<option value=\"v1-naive\">v1-naive</option>")));
    }
}
