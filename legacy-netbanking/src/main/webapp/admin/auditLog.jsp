<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="com.bank.dao.AuditLog,java.util.List" %>
<%
    String ctx = request.getContextPath();
%>
<html>
<head><title>Admin - Audit Log - ABC Bank</title><link rel="stylesheet" type="text/css" href="<%= ctx %>/css/style.css"/></head>
<body>
<jsp:include page="/common/header.jsp"/>
<div class="content">
    <h2>Admin - Audit Log</h2>
    <p>
        <a href="<%= ctx %>/adminUsers.do">Users</a> |
        <a href="<%= ctx %>/adminAccounts.do">Accounts</a> |
        <a href="<%= ctx %>/adminAuditLog.do">Audit Log</a>
    </p>
    <% String error = (String) request.getAttribute("error"); if (error != null) { %><p class="error-msg"><%= error %></p><% } %>
    <% List entries = (List) request.getAttribute("entries"); if (entries != null && !entries.isEmpty()) { %>
    <table class="data-table">
        <tr><th>ID</th><th>Event</th><th>User ID</th><th>Description</th><th>IP Address</th><th>Timestamp</th></tr>
        <% for (Object o : entries) { AuditLog e = (AuditLog) o; %>
        <tr>
            <td><%= e.getId() %></td>
            <td><%= e.getEventType() %></td>
            <td><%= e.getUserId() != null ? e.getUserId() : "-" %></td>
            <td><%= e.getDescription() != null ? e.getDescription() : "" %></td>
            <td><%= e.getIpAddress() != null ? e.getIpAddress() : "" %></td>
            <td><%= e.getTimestamp() != null ? e.getTimestamp() : "" %></td>
        </tr>
        <% } %>
    </table>
    <% } else { %><p>No audit log entries found.</p><% } %>
</div>
<jsp:include page="/common/footer.jsp"/>
</body></html>
