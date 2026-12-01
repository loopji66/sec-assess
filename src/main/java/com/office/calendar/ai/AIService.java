package com.office.calendar.ai;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class AIService {

    public String getSummary(String text) {

        RestTemplate restTemplate =
                new RestTemplate();

        String url =
                "http://localhost:8000/summary";

        Map<String, String> request =
                new HashMap<>();

        request.put("text", text);

        ResponseEntity<Map> response =
                restTemplate.postForEntity(
                        url,
                        request,
                        Map.class
                );

        return response.getBody()
                .get("summary")
                .toString();
    }
}
