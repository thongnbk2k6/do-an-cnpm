package com.example.backend.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import tools.jackson.databind.json.JsonMapper;



@Component
public class EmailRenderer{
    private final TemplateEngine templates;
    private final JsonMapper jsonMapper;
    private final String publicUrl;

    public EmailRenderer(TemplateEngine templates, JsonMapper jsonMapper, @Value("${app.mail.public-url}") String publicUrl) {
        this.templates = templates;
        this.jsonMapper = jsonMapper;
        this.publicUrl = publicUrl;
    }


    @SuppressWarnings("unchecked")
    public String render(String template,  String payloadJson){
        Map<String, Object> vars = new HashMap<>(jsonMapper.readValue(payloadJson, Map.class));

        vars.put("publicUrl", publicUrl);

        Context context = new Context();
        context.setVariables(vars);

        return templates.process(template, context);
    }
}