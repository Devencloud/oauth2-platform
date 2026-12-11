package com.dev.auth_server.controller;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.dev.auth_server.user.KillSwitchService;
import com.dev.auth_server.user.UserRepository;

// Admin only (see SecurityConfig): list users, disable (kill switch) or enable them.
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserRepository users;
    private final KillSwitchService killSwitch;

    public AdminUserController(UserRepository users, KillSwitchService killSwitch) {
        this.users = users;
        this.killSwitch = killSwitch;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", users.findAll(Sort.by("email")));
        return "admin-users";
    }

    @PostMapping("/{id}/disable")
    public String disable(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            int revoked = killSwitch.disable(id);
            redirect.addFlashAttribute("message", "User disabled. Sessions revoked: " + revoked);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("message", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/enable")
    public String enable(@PathVariable Long id, RedirectAttributes redirect) {
        killSwitch.enable(id);
        redirect.addFlashAttribute("message", "User enabled.");
        return "redirect:/admin/users";
    }
}