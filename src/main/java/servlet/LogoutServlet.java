package servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import entity.TaiKhoan;
import utils.RoleUtils;

import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        boolean customerSession = false;
        if (session != null) {
            Object userValue = session.getAttribute("user");
            customerSession = userValue instanceof TaiKhoan
                    && RoleUtils.isCustomerRole(((TaiKhoan) userValue).getVaiTro());
            session.invalidate();
        }

        response.sendRedirect(request.getContextPath() + (customerSession
                ? "/login?sessionExpired=1"
                : "/login"));
    }
}
