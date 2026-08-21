<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.List" %>
<%
    String ctx = request.getContextPath();
    Integer totalUsers    = (Integer)   request.getAttribute("totalUsers");
    Integer totalAccounts = (Integer)   request.getAttribute("totalAccounts");
    Object  totalBalance  =             request.getAttribute("totalBalance");
    Integer recentTxCount = (Integer)   request.getAttribute("recentTxCount");
    Object  recentVolume  =             request.getAttribute("recentVolume");
    List    dailyVolume   = (List)      request.getAttribute("dailyVolume");
%>
<html>
<head>
    <title>Admin - Dashboard - ABC Bank</title>
    <link rel="stylesheet" type="text/css" href="<%= ctx %>/css/style.css"/>
    <style>
        .kpi-row { display:flex; gap:16px; flex-wrap:wrap; margin-bottom:24px; }
        .kpi-card { background:#f5f5f5; border:1px solid #ddd; border-radius:6px;
                    padding:16px 24px; min-width:160px; flex:1; text-align:center; }
        .kpi-card .value { font-size:2em; font-weight:bold; color:#2a5298; }
        .kpi-card .label { font-size:0.9em; color:#555; margin-top:4px; }
    </style>
</head>
<body>
<jsp:include page="/common/header.jsp"/>
<div class="content">
    <h2>Admin - Dashboard</h2>
    <p>
        <a href="<%= ctx %>/adminDashboard.do">Dashboard</a> |
        <a href="<%= ctx %>/adminUsers.do">Users</a> |
        <a href="<%= ctx %>/adminAccounts.do">Accounts</a> |
        <a href="<%= ctx %>/adminAuditLog.do">Audit Log</a>
    </p>
    <% String error = (String) request.getAttribute("error"); if (error != null) { %><p class="error-msg"><%= error %></p><% } %>

    <div class="kpi-row">
        <div class="kpi-card">
            <div class="value"><%= totalUsers != null ? totalUsers : "-" %></div>
            <div class="label">Total Users</div>
        </div>
        <div class="kpi-card">
            <div class="value"><%= totalAccounts != null ? totalAccounts : "-" %></div>
            <div class="label">Total Accounts</div>
        </div>
        <div class="kpi-card">
            <div class="value"><%= totalBalance != null ? totalBalance : "-" %></div>
            <div class="label">Total Balance</div>
        </div>
        <div class="kpi-card">
            <div class="value"><%= recentTxCount != null ? recentTxCount : "-" %></div>
            <div class="label">Transfers (Last 30 Days)</div>
        </div>
        <div class="kpi-card">
            <div class="value"><%= recentVolume != null ? recentVolume : "-" %></div>
            <div class="label">Volume (Last 30 Days)</div>
        </div>
    </div>

    <h3>Daily Transfer Volume — Last 7 Days</h3>
    <canvas id="volumeChart" width="700" height="300" style="max-width:100%;"></canvas>

    <%
        StringBuilder labels = new StringBuilder("[");
        StringBuilder data   = new StringBuilder("[");
        if (dailyVolume != null) {
            for (int i = 0; i < dailyVolume.size(); i++) {
                String[] row = (String[]) dailyVolume.get(i);
                if (i > 0) { labels.append(","); data.append(","); }
                labels.append("'").append(row[0]).append("'");
                data.append(row[1]);
            }
        }
        labels.append("]");
        data.append("]");
    %>

    <script src="https://cdn.jsdelivr.net/npm/chart.js@3.9.1/dist/chart.min.js"></script>
    <script>
        (function() {
            var ctx = document.getElementById('volumeChart').getContext('2d');
            new Chart(ctx, {
                type: 'bar',
                data: {
                    labels: <%= labels %>,
                    datasets: [{
                        label: 'Transfer Volume',
                        data: <%= data %>,
                        backgroundColor: 'rgba(42,82,152,0.6)',
                        borderColor: 'rgba(42,82,152,1)',
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    scales: { y: { beginAtZero: true } }
                }
            });
        })();
    </script>
</div>
<jsp:include page="/common/footer.jsp"/>
</body>
</html>
