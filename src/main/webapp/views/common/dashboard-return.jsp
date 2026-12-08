<%@ page import="entity.TaiKhoan,utils.RoleUtils" %>
<%
    Object returnUserObject = session.getAttribute("user");
    TaiKhoan returnUser = returnUserObject instanceof TaiKhoan ? (TaiKhoan) returnUserObject : null;
    String returnRole = returnUser != null ? returnUser.getVaiTro() : null;
    String returnPath = RoleUtils.homePath(returnRole);
    String returnLabel = RoleUtils.isManagerRole(returnRole) ? "Dashboard" : "trang chủ";
%>
<div class="dashboard-return-row">
  <a class="dashboard-return-link"
     href="<%= request.getContextPath() + returnPath %>"
     aria-label="Quay lại <%= returnLabel %>"
     title="Quay lại <%= returnLabel %>">
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path d="M15 18l-6-6 6-6M9 12h12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
    </svg>
    <span>Quay lại <%= returnLabel %></span>
  </a>
</div>
