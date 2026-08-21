package com.bank.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Synchroniser-token CSRF protection utility (Issue #2).
 *
 * Flow:
 *   1. On GET (form display): call generateToken(session) — stores token in session,
 *      returns it so the action can expose it as a request attribute.
 *   2. On POST (form submit): call validateToken(request, session) — compares the
 *      submitted token against the session token. Single-use: token is cleared after
 *      validation so replay attacks are rejected.
 */
public class CsrfUtil {

    /** Session attribute key where the current token is stored. */
    public static final String SESSION_KEY = "csrfToken";

    /** Form / request parameter name expected on POST. */
    public static final String PARAM_NAME  = "csrfToken";

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Generates a new CSRF token, stores it in the session, and returns it.
     */
    public static String generateToken(HttpSession session) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_KEY, token);
        return token;
    }

    /**
     * Validates the CSRF token submitted with the request.
     * Clears the session token after validation (single-use).
     *
     * @return true if the submitted token matches the session token
     */
    public static boolean validateToken(HttpServletRequest request, HttpSession session) {
        if (session == null) return false;
        String sessionToken = (String) session.getAttribute(SESSION_KEY);
        String submittedToken = request.getParameter(PARAM_NAME);
        // Always remove the token so it cannot be replayed
        session.removeAttribute(SESSION_KEY);
        return sessionToken != null && sessionToken.equals(submittedToken);
    }
}
