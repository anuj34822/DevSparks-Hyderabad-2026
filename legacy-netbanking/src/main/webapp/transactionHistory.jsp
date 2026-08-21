<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="com.bank.dao.Account,com.bank.dao.Transaction,com.bank.dao.User,java.util.List" %>
<%
    String ctx = request.getContextPath();
%>
<html>
<head>
    <title>Transaction History - ABC Bank</title>
    <link rel="stylesheet" type="text/css" href="<%= ctx %>/css/style.css"/>
</head>
<body>
<jsp:include page="/common/header.jsp"/>
<div class="content">
    <h2>Transaction History</h2>
    <%
        String error = (String) request.getAttribute("error");
        if (error != null) { %><p class="error-msg"><%= error %></p><% }
        List accounts = (List) request.getAttribute("accounts");
        Integer selectedAccountId = (Integer) request.getAttribute("selectedAccountId");
        Integer currentPage = (Integer) request.getAttribute("currentPage");
        Integer totalPages  = (Integer) request.getAttribute("totalPages");
        if (currentPage == null) currentPage = 1;
        if (totalPages  == null) totalPages  = 1;
        if (accounts != null && !accounts.isEmpty()) {
    %>
    <form action="<%= ctx %>/transactionHistory.do" method="get">
        <table class="form-table" border="0"><tr><td>Select Account:</td><td>
            <select name="accountId" onchange="this.form.submit()">
                <option value="">-- Select --</option>
                <% for (Object o : accounts) { Account acc = (Account) o;
                   String sel = (selectedAccountId != null && selectedAccountId.intValue() == acc.getId()) ? " selected" : ""; %>
                <option value="<%= acc.getId() %>"<%= sel %>><%= acc.getAccountNumber() %> (<%= acc.getBalance() %>)</option>
                <% } %>
            </select>
        </td></tr></table>
    </form>
    <% }
        List transactions = (List) request.getAttribute("transactions");
        if (transactions != null && !transactions.isEmpty()) {
    %>
    <table class="data-table">
        <tr><th>Date</th><th>From</th><th>To</th><th>Amount</th><th>Description</th></tr>
    <% for (Object o : transactions) {
            Transaction tx = (Transaction) o;
            String amtDisplay = tx.getAmount().toString();
            if (selectedAccountId != null && tx.getFromAccountId() == selectedAccountId.intValue()) amtDisplay = "-" + amtDisplay;
    %>
        <tr>
            <td><%= tx.getTimestamp() != null ? tx.getTimestamp() : "" %></td>
            <td><%= tx.getFromAccountNumber() != null ? tx.getFromAccountNumber() : "" %></td>
            <td><%= tx.getToAccountNumber() != null ? tx.getToAccountNumber() : "" %></td>
            <td><%= amtDisplay %></td>
            <td><%= tx.getDescription() != null ? tx.getDescription() : "" %></td>
        </tr>
    <% } %>
    </table>
    <%-- Download statement --%>
    <% if (selectedAccountId != null) { %>
    <p><a href="<%= ctx %>/statementPdf.do?accountId=<%= selectedAccountId %>">&#128196; Download Statement (PDF)</a></p>
    <% } %>
    <%-- Pagination controls --%>
    <% if (selectedAccountId != null) { %>
    <div class="pagination" style="margin-top:10px;">
        <% if (currentPage > 1) { %>
        <a href="<%= ctx %>/transactionHistory.do?accountId=<%= selectedAccountId %>&page=<%= currentPage - 1 %>">&laquo; Previous</a>
        <% } else { %>
        <span class="disabled">&laquo; Previous</span>
        <% } %>
        &nbsp; Page <%= currentPage %> of <%= totalPages %> &nbsp;
        <% if (currentPage < totalPages) { %>
        <a href="<%= ctx %>/transactionHistory.do?accountId=<%= selectedAccountId %>&page=<%= currentPage + 1 %>">Next &raquo;</a>
        <% } else { %>
        <span class="disabled">Next &raquo;</span>
        <% } %>
    </div>
    <% } %>
    <% } else if (selectedAccountId != null) { %><p>No transactions for this account.</p><% } %>
</div>
<jsp:include page="/common/footer.jsp"/>
</body>
</html>
