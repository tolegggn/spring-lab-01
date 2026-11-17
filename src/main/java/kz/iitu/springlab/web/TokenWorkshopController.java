package kz.iitu.springlab.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TokenWorkshopController {
    @GetMapping("/lab11")
    public String workshop() { return "lab11/workshop"; }
}
