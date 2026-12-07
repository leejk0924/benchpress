package com.benchpress.admin;

import com.benchpress.coupon.CouponIssuer;
import com.benchpress.ops.LoadRun;
import com.benchpress.ops.LoadRunRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final LoadRunRepository loadRunRepository;
    private final List<String> variants;

    public AdminController(LoadRunRepository loadRunRepository, List<CouponIssuer> issuers) {
        this.loadRunRepository = loadRunRepository;
        this.variants = issuers.stream().map(CouponIssuer::variant).sorted().toList();
    }

    @GetMapping
    public String index() {
        return "admin/index";
    }

    @GetMapping("/runs")
    public String runs(Model model) {
        model.addAttribute("runs", loadRunRepository.findTop100ByOrderByIdDesc());
        return "admin/runs";
    }

    @GetMapping("/runs/compare")
    public String compare(@RequestParam Long a, @RequestParam Long b, Model model) {
        model.addAttribute("a", findRun(a));
        model.addAttribute("b", findRun(b));
        return "admin/compare";
    }

    @GetMapping("/playground")
    public String playground(Model model) {
        model.addAttribute("variants", variants);
        return "admin/playground";
    }

    private LoadRun findRun(Long id) {
        return loadRunRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "실행 기록이 없습니다: " + id));
    }
}
