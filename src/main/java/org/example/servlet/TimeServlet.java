package org.example.servlet;

import javax.servlet.ServletException;
import javax.servlet.http.*;
import javax.servlet.annotation.WebServlet;

import org.example.util.ThymeleafConfig;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;

import java.io.IOException;
import java.time.*;
import java.time.format.DateTimeFormatter;

@WebServlet("/time")
public class TimeServlet extends HttpServlet {

    private transient TemplateEngine templateEngine;

    @Override
    public void init() {
        templateEngine = ThymeleafConfig.createTemplateEngine(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("text/html;charset=UTF-8");

        String timezoneParam = req.getParameter("timezone");

        // Нормализация (UTC+3 → UTC 3)
        if (timezoneParam != null) {
            timezoneParam = timezoneParam.replace(" ", "+");
        }

        // 1. query → cookie → UTC
        if (timezoneParam == null || timezoneParam.isEmpty()) {
            timezoneParam = getTimezoneFromCookie(req);
        }

        if (timezoneParam == null || timezoneParam.isEmpty()) {
            timezoneParam = "UTC";
        }

        ZoneId zone;

        try {
            if (timezoneParam.equalsIgnoreCase("UTC")) {
                zone = ZoneOffset.UTC;

            } else if (timezoneParam.startsWith("UTC")) {
                String offset = timezoneParam.replace("UTC", "");

                if (offset.matches("[+-]\\d+")) {
                    int hours = Integer.parseInt(offset);
                    zone = ZoneOffset.ofHours(hours);
                } else {
                    zone = ZoneOffset.of(offset);
                }

            } else {
                zone = ZoneId.of(timezoneParam);
            }

        } catch (Exception e) {
            zone = ZoneOffset.UTC;
            timezoneParam = "UTC";
        }

        // Сохраняем cookie только если timezone пришёл из query
        if (req.getParameter("timezone") != null && !req.getParameter("timezone").isEmpty()) {
            Cookie cookie = new Cookie("lastTimezone", timezoneParam);
            cookie.setMaxAge(60 * 60 * 24 * 30); // 30 дней
            cookie.setPath("/");
            resp.addCookie(cookie);
        }

        LocalDateTime now = LocalDateTime.now(zone);

        String formattedTime = now.format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        );

        WebContext context = new WebContext(req, resp, getServletContext());
        context.setVariable("time", formattedTime);
        context.setVariable("timezone", timezoneParam);

        templateEngine.process("time", context, resp.getWriter());

        System.out.println("timezone param = " + req.getParameter("timezone"));
        System.out.println("final timezone = " + timezoneParam);
    }

    private String getTimezoneFromCookie(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();

        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("lastTimezone".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}