package com.example.serviceb;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ProcessController {

    @GetMapping("/process")
    public Map<String, String> process(@RequestParam String input) {
        return Map.of("result", "serviceB_" + input);
    }
}
