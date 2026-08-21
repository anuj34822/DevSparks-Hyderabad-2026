package com.bank.actions;

import com.bank.dao.Account;
import com.bank.dao.AccountDAO;
import com.bank.dao.User;
import com.bank.util.CsrfUtil;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.sql.SQLException;
import java.util.List;

/**
 * Struts Action - loads transfer form with user's accounts.
 * Generates a CSRF token for the form (Issue #2).
 */
public class TransferFormAction extends Action {

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        HttpSession session = request.getSession(false);
        User user = (User) (session != null ? session.getAttribute("user") : null);
        if (user == null) {
            return mapping.findForward("login");
        }

        AccountDAO accountDAO = new AccountDAO();
        List<Account> accounts = null;
        try {
            accounts = accountDAO.findByUserId(user.getId());
        } catch (SQLException e) {
            request.setAttribute("error", "Database error.");
        }

        // Generate and expose CSRF token for the transfer form (Issue #2)
        String csrfToken = CsrfUtil.generateToken(request.getSession(true));
        request.setAttribute("csrfToken", csrfToken);
        request.setAttribute("accounts", accounts);
        request.setAttribute("user", user);
        return mapping.findForward("success");
    }
}
