package servlet;

import entity.TaiKhoan;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import utils.RoleUtils;

import java.io.IOException;

@WebServlet("/customer-session")
public class CustomerSessionServlet extends HttpServlet {
    private static final int CUSTOMER_IDLE_TIMEOUT_SECONDS = 600;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Object userValue = session != null ? session.getAttribute("user") : null;
        if (!(userValue instanceof TaiKhoan)
                || !RoleUtils.isCustomerRole(((TaiKhoan) userValue).getVaiTro())) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        session.setMaxInactiveInterval(CUSTOMER_IDLE_TIMEOUT_SECONDS);
        session.setAttribute("customerLastActivityAt", System.currentTimeMillis());
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
