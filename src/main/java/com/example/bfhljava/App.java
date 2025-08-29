package com.example.bfhljava;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class App {

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Bean
    RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(15))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Bean
    CommandLineRunner run(RestTemplate http) {
        return args -> {
           
            Map<String, Object> genBody = new HashMap<>();
            genBody.put("name",   "Akansha Chaudhuri");   
            genBody.put("regNo",  "22BEC0189");           
            genBody.put("email",  "akansha.chaudhuri2022@vitstudent.ac.in"); 

            System.out.println("📤 Sending body: " + genBody);

            String generateUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            HttpHeaders genHeaders = new HttpHeaders();
            genHeaders.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> genReq = new HttpEntity<>(genBody, genHeaders);

            try {
                ResponseEntity<Map> genResp = http.postForEntity(generateUrl, genReq, Map.class);
                Map<?, ?> payload = genResp.getBody();
                System.out.println("✅ Webhook response: " + payload);

                if (payload == null) {
                    System.err.println("❌ No response body from generateWebhook");
                    return;
                }

                String accessToken = payload.get("accessToken").toString();
                String webhook = payload.containsKey("webhook")
                        ? payload.get("webhook").toString()
                        : "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

              
                String finalQuery =
                        "SELECT \n" +
                        "    p.AMOUNT AS SALARY,\n" +
                        "    CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,\n" +
                        "    TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,\n" +
                        "    d.DEPARTMENT_NAME\n" +
                        "FROM PAYMENTS p\n" +
                        "JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID\n" +
                        "JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID\n" +
                        "WHERE DAY(p.PAYMENT_TIME) <> 1\n" +
                        "ORDER BY p.AMOUNT DESC\n" +
                        "LIMIT 1;";

                Map<String, String> answer = Map.of("finalQuery", finalQuery);

                HttpHeaders submitHeaders = new HttpHeaders();
                submitHeaders.setContentType(MediaType.APPLICATION_JSON);
                submitHeaders.set("Authorization", accessToken);

                HttpEntity<Map<String, String>> submitReq = new HttpEntity<>(answer, submitHeaders);

                ResponseEntity<String> submitResp = http.postForEntity(webhook, submitReq, String.class);

                // Retry with Bearer prefix if unauthorized
                if (submitResp.getStatusCode().value() == 401) {
                    submitHeaders.set("Authorization", "Bearer " + accessToken);
                    submitResp = http.postForEntity(webhook, new HttpEntity<>(answer, submitHeaders), String.class);
                }

                System.out.println("📤 Submitted SQL to: " + webhook);
                System.out.println("✅ Submit status: " + submitResp.getStatusCode());
                System.out.println("✅ Submit body: " + submitResp.getBody());

            } catch (Exception ex) {
                System.err.println("❌ Error in process:");
                ex.printStackTrace();
            }

            System.out.println("🎯 App finished run() without crash.");
        };
    }
}
