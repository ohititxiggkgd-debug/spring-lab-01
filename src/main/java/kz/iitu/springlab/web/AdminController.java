package kz.iitu.springlab.web;

import kz.iitu.springlab.security.AppUserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.TreeSet;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AppUserRepository users;

    public AdminController(AppUserRepository users) {
        this.users = users;
    }

    @GetMapping
    public String users(Model model) {
        List<UserRow> rows = users.findAllByOrderByUsername().stream()
                .map(u -> new UserRow(u.getUsername(), u.isEnabled(), String.join(", ", new TreeSet<>(u.getRoles()))))
                .toList();
        model.addAttribute("users", rows);
        return "admin/users";
    }

    /** Only what the page needs — never the password hash. */
    public record UserRow(String username, boolean enabled, String roles) { }
}
