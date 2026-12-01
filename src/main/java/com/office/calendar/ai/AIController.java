package com.office.calendar.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    @PostMapping("/summary")
    public Map<String, String> summary(
            @RequestBody Map<String, String> body) {

        String text = body.get("text");

        String result =
                aiService.getSummary(text);

        return Map.of(
                "summary",
                result
        );
    }
}
