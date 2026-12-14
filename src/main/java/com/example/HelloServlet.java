package com.example;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class HelloServlet extends HttpServlet {
    // Demo-only in-memory storage. Data resets when the application/server restarts.
    private static final Map<String, String> PARKING_SLOTS = new LinkedHashMap<>();

    @Override
    public void init() throws ServletException {
        synchronized (PARKING_SLOTS) {
            if (PARKING_SLOTS.isEmpty()) {
                for (int i = 1; i <= 12; i++) {
                    PARKING_SLOTS.put(String.format("P%02d", i), null);
                }
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println(pageStart("Parking Dashboard"));
            out.println("<main class='container'>");
            out.println("<div class='heading'><div><p class='eyebrow'>SMART PARKING</p><h1>Parking Dashboard</h1>");
            out.println("<p class='muted'>Check live demo slot availability and reserve a space.</p></div>");
            out.println("<a class='button secondary' href='index.html'>Home</a></div>");

            int available = 0;
            synchronized (PARKING_SLOTS) {
                for (String vehicle : PARKING_SLOTS.values()) {
                    if (vehicle == null) available++;
                }
                out.println("<section class='stats'><div class='stat'><span>Total slots</span><strong>"
                        + PARKING_SLOTS.size() + "</strong></div><div class='stat'><span>Available</span><strong>"
                        + available + "</strong></div><div class='stat'><span>Occupied</span><strong>"
                        + (PARKING_SLOTS.size() - available) + "</strong></div></section>");

                out.println("<section class='panel'><h2>Parking Slot Status</h2><div class='slot-grid'>");
                for (Map.Entry<String, String> entry : PARKING_SLOTS.entrySet()) {
                    boolean free = entry.getValue() == null;
                    out.println("<div class='slot " + (free ? "free" : "occupied") + "'><strong>"
                            + entry.getKey() + "</strong><span>" + (free ? "Available" : "Occupied")
                            + "</span></div>");
                }
                out.println("</div><p class='legend'><span class='dot green'></span> Available"
                        + " &nbsp;&nbsp; <span class='dot red'></span> Occupied</p></section>");
            }

            out.println("<section class='panel'><h2>Release a Parking Slot</h2>");
            out.println("<form action='release' method='post' class='inline-form'>");
            out.println("<label for='releaseSlot'>Select occupied slot</label><select id='releaseSlot' name='slot' required>");
            synchronized (PARKING_SLOTS) {
                for (Map.Entry<String, String> entry : PARKING_SLOTS.entrySet()) {
                    if (entry.getValue() != null) {
                        out.println("<option value='" + entry.getKey() + "'>" + entry.getKey()
                                + " - " + escape(entry.getValue()) + "</option>");
                    }
                }
            }
            out.println("</select><button class='button' type='submit'>Release Slot</button></form>");
            out.println("<p class='muted small'>A released slot becomes available again.</p></section>");
            out.println("</main>" + pageEnd());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getServletPath();

        if ("/release".equals(action)) {
            releaseSlot(request, response);
        } else {
            bookSlot(request, response);
        }
    }

    private void bookSlot(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String owner = clean(request.getParameter("owner"));
        String vehicle = clean(request.getParameter("vehicle"));
        String slot = clean(request.getParameter("slot"));

        if (owner.isEmpty() || vehicle.isEmpty() || slot.isEmpty()
                || owner.length() > 60 || vehicle.length() > 20) {
            showMessage(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid details",
                    "Please enter your name, vehicle number and select a parking slot.");
            return;
        }

        boolean booked = false;
        synchronized (PARKING_SLOTS) {
            if (PARKING_SLOTS.containsKey(slot) && PARKING_SLOTS.get(slot) == null) {
                PARKING_SLOTS.put(slot, vehicle);
                booked = true;
            }
        }

        if (booked) {
            showMessage(response, HttpServletResponse.SC_OK, "Booking Confirmed",
                    "Thank you, " + escape(owner) + ". Your vehicle " + escape(vehicle)
                            + " has been assigned slot " + escape(slot) + ".");
        } else {
            showMessage(response, HttpServletResponse.SC_CONFLICT, "Slot Not Available",
                    "That slot is already occupied or does not exist. Please choose another slot.");
        }
    }

    private void releaseSlot(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String slot = clean(request.getParameter("slot"));
        boolean released = false;
        synchronized (PARKING_SLOTS) {
            if (PARKING_SLOTS.containsKey(slot) && PARKING_SLOTS.get(slot) != null) {
                PARKING_SLOTS.put(slot, null);
                released = true;
            }
        }
        if (released) {
            showMessage(response, HttpServletResponse.SC_OK, "Slot Released",
                    "Parking slot " + escape(slot) + " is now available.");
        } else {
            showMessage(response, HttpServletResponse.SC_BAD_REQUEST, "Unable to Release Slot",
                    "The selected slot is not currently occupied.");
        }
    }

    private void showMessage(HttpServletResponse response, int status, String title, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println(pageStart(title));
            out.println("<main class='container'><section class='panel message'><h1>" + title + "</h1>");
            out.println("<p>" + message + "</p><a class='button' href='parking'>Back to Dashboard</a>");
            out.println("</section></main>" + pageEnd());
        }
    }

    private String pageStart(String title) {
        return "<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<title>" + title + " | ParkSmart</title><style>"
                + "*{box-sizing:border-box}body{margin:0;font-family:Arial,sans-serif;background:#f3f6fb;color:#243047}"
                + "header{background:#173b70;color:white;padding:20px 8%;display:flex;justify-content:space-between;align-items:center}"
                + "header a{color:white;text-decoration:none;margin-left:18px}.container{max-width:1050px;margin:38px auto;padding:0 22px}"
                + ".heading{display:flex;justify-content:space-between;align-items:center;gap:15px}.eyebrow{color:#1769d2;font-size:12px;font-weight:bold;letter-spacing:2px;margin-bottom:5px}"
                + "h1{color:#173b70;margin:5px 0 10px}.muted{color:#667085}.small{font-size:13px}"
                + ".stats{display:grid;grid-template-columns:repeat(3,1fr);gap:15px;margin:25px 0}"
                + ".stat,.panel{background:white;padding:22px;border-radius:12px;box-shadow:0 3px 14px #1b355510}"
                + ".stat span{display:block;color:#667085}.stat strong{display:block;font-size:30px;color:#173b70;margin-top:8px}"
                + ".panel{margin:20px 0}.slot-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(115px,1fr));gap:12px;margin-top:18px}"
                + ".slot{padding:18px 10px;text-align:center;border-radius:9px;border:1px solid}.slot strong,.slot span{display:block}"
                + ".slot span{font-size:13px;margin-top:7px}.free{background:#eaf8f0;border-color:#9ad7b2;color:#167344}"
                + ".occupied{background:#fff0ef;border-color:#f2aaa5;color:#b42318}.legend{font-size:13px;color:#667085;margin-top:18px}"
                + ".dot{display:inline-block;width:9px;height:9px;border-radius:50%}.green{background:#20a464}.red{background:#d92d20}"
                + "label{display:block;font-weight:bold;margin:12px 0 6px}input,select{width:100%;padding:12px;border:1px solid #cbd5e1;border-radius:6px;background:white}"
                + ".form-grid{display:grid;grid-template-columns:1fr 1fr 1fr;gap:14px}.button{display:inline-block;background:#1769d2;color:white;padding:12px 18px;border:0;border-radius:7px;text-decoration:none;cursor:pointer;margin-top:18px}"
                + ".secondary{background:#e7effb;color:#173b70;margin:0}.inline-form{display:flex;align-items:end;gap:14px;flex-wrap:wrap}.inline-form select{min-width:220px}"
                + ".message{padding:35px}.message p{line-height:1.6}footer{text-align:center;padding:25px;color:#667085}"
                + "@media(max-width:650px){.stats{grid-template-columns:1fr}.form-grid{grid-template-columns:1fr}.heading{align-items:flex-start;flex-direction:column}.inline-form{display:block}}"
                + "</style></head><body><header><strong>ParkSmart</strong><nav><a href='index.html'>Home</a><a href='parking'>Dashboard</a></nav></header>";
    }

    private String pageEnd() {
        return "<footer>ParkSmart - Smart Parking Management System | Java Servlet Demo</footer></body></html>";
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#x27;");
    }
}
