package com.smartbite.service;

import com.smartbite.config.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/** Java -> Python REST client. Only the Java backend talks to Flask, after it has checked authorization. */
@Service
public class FitnessClient {
    private final RestTemplate rest;
    private final String base;
    private final String key;

    public FitnessClient(@Value("${fitness.service.url}") String base, @Value("${fitness.service.key}") String key) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(8000);
        this.rest = new RestTemplate(f);
        this.base = base;
        this.key = key;
    }

    private Object post(String path, Object body) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("X-Service-Key", key);
        try {
            return rest.postForObject(base + path, new HttpEntity<>(body, h), Object.class);
        } catch (ResourceAccessException e) {
            throw new ApiException(503, "Fitness service is not running. Start it with: python app.py (in backend-python)");
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().value() == 400) throw new ApiException(400, "Invalid fitness data");
            throw new ApiException(502, "Fitness service error");
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> postMap(String path, Object body) { return (Map<String, Object>) post(path, body); }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> postList(String path, Object body) { return (List<Map<String, Object>>) post(path, body); }
}
