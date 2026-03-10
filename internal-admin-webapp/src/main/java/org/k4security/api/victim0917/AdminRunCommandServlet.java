package org.k4security.api.victim0917;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/v2/admin/run")
public class AdminRunCommandServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
	String pathInfo = req.getPathInfo();
	resp.setContentType("html/text");
	String cmd = req.getParameter("cmd");
	PrintWriter out = resp.getWriter();
	out.println(String.format(
		"<html><head><title>Admin Endpoints(run?cmd=$cmd)</title></head><body><h2>Path-info=%s</h2>",
		pathInfo));
	out.println(String.format("<p><h3>Following is result of command `%s`:</h3>", cmd));
	String commandOutput = doCommand(cmd);
	out.println(
		String.format("<pre>%s</pre><pre>--------------EOF-------------</pre></body></html>", commandOutput));

	// Pendo Track Event: admin_command_executed
	Map<String, String> props = new LinkedHashMap<>();
	props.put("command", cmd != null ? cmd : "");
	props.put("remoteAddr", req.getRemoteAddr());
	props.put("userAgent", req.getHeader("User-Agent") != null ? req.getHeader("User-Agent") : "");
	props.put("executionSuccess", String.valueOf(commandOutput != null && !commandOutput.isEmpty()));
	props.put("responseStatus", String.valueOf(resp.getStatus()));
	PendoTracker.track("admin_command_executed", "system", "system", props, req);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
	doGet(req, resp);
    }

    protected String doCommand(String command) throws IOException {
	StringBuffer buf = new StringBuffer();

	Process process = Runtime.getRuntime().exec(command);
	InputStream inputStream = process.getInputStream();
	BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
	String line;

	while ((line = bufferedReader.readLine()) != null) {
	    buf.append(line).append('\n');
	}
	return buf.toString();
    }

}
