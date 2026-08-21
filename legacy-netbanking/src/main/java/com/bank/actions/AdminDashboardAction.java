package com.bank.actions;

import com.bank.dao.AccountDAO;
import com.bank.dao.TransactionDAO;
import com.bank.dao.User;
import com.bank.dao.UserDAO;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Admin analytics dashboard action (Issue #5).
 */
public class AdminDashboardAction extends Action {

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        HttpSession session = request.getSession(false);
        User user = (User) (session != null ? session.getAttribute("user") : null);
        if (user == null || !user.isAdmin()) {
            return mapping.findForward("login");
        }

        UserDAO userDAO = new UserDAO();
        AccountDAO accountDAO = new AccountDAO();
        TransactionDAO transactionDAO = new TransactionDAO();

        try {
            int totalUsers = userDAO.count();
            int totalAccounts = accountDAO.findAll().size();
            BigDecimal totalBalance = accountDAO.totalBalance();
            int recentTxCount = transactionDAO.countRecent(30);
            BigDecimal recentVolume = transactionDAO.volumeRecent(30);
            List<String[]> dailyVolume = transactionDAO.dailyVolume(7);

            request.setAttribute("totalUsers", totalUsers);
            request.setAttribute("totalAccounts", totalAccounts);
            request.setAttribute("totalBalance", totalBalance);
            request.setAttribute("recentTxCount", recentTxCount);
            request.setAttribute("recentVolume", recentVolume);
            request.setAttribute("dailyVolume", dailyVolume);
        } catch (SQLException e) {
            request.setAttribute("error", "Database error loading dashboard.");
        }

        return mapping.findForward("success");
    }
}
