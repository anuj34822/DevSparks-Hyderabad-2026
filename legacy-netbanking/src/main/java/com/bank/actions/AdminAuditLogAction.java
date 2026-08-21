package com.bank.actions;

import com.bank.dao.AuditLog;
import com.bank.dao.AuditLogDAO;
import com.bank.dao.User;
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
 * Admin action - displays recent audit log entries (Issue #6).
 */
public class AdminAuditLogAction extends Action {

    private static final int RECENT_LIMIT = 100;

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        HttpSession session = request.getSession(false);
        User user = (User) (session != null ? session.getAttribute("user") : null);
        if (user == null || !user.isAdmin()) {
            return mapping.findForward("login");
        }

        AuditLogDAO auditLogDAO = new AuditLogDAO();
        List<AuditLog> entries = null;
        try {
            entries = auditLogDAO.findRecent(RECENT_LIMIT);
        } catch (SQLException e) {
            request.setAttribute("error", "Database error loading audit log.");
        }

        request.setAttribute("entries", entries);
        return mapping.findForward("success");
    }
}
