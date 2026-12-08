<%@ page import="entity.TaiKhoan,utils.RoleUtils" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<%
  TaiKhoan user = (TaiKhoan) request.getAttribute("user");
  String roleLabel = RoleUtils.displayRole(user != null ? user.getVaiTro() : null);
%>

<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <title>Dashboard quản lý</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=161">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/refresh-ui.css?v=1">
</head>
<body class="dashboard-page">

<div class="layout">
  <jsp:include page="/views/common/sidebar.jsp"/>

  <div class="main-content">
    <div class="topbar">
      <h1>Dashboard quản lý</h1>
      <div class="user-box">
        Xin chào:
        <b><%= user != null ? user.getTenDangNhap() : "" %></b>
        | Vai trò:
        <b><%= roleLabel %></b>
      </div>
    </div>

    <div class="content-box">
      <div class="page-header">
        <h2>Chức năng quản lý</h2>
        <div class="page-actions">
          <a class="btn btn-add" href="${pageContext.request.contextPath}/sanpham?action=add">
            + Thêm sản phẩm
          </a>
        </div>
      </div>

      <nav class="dashboard-quick-actions" aria-label="Thao tác nhanh">
        <a class="quick-action-card" href="${pageContext.request.contextPath}/hoadon"><span class="quick-action-icon">₫</span><span><b>Thanh toán</b><small>Mở hóa đơn</small></span><span class="quick-action-arrow">→</span></a>
        <a class="quick-action-card" href="${pageContext.request.contextPath}/dathang"><span class="quick-action-icon">▤</span><span><b>Đơn hàng</b><small>${tongDonDangXuLy} đơn đang xử lý</small></span><span class="quick-action-arrow">→</span></a>
        <a class="quick-action-card" href="${pageContext.request.contextPath}/sanpham?lowStock=1"><span class="quick-action-icon">◌</span><span><b>Tồn kho thấp</b><small>${tongSanPhamSapHet} sản phẩm cần chú ý</small></span><span class="quick-action-arrow">→</span></a>
        <a class="quick-action-card" href="${pageContext.request.contextPath}/khachhang"><span class="quick-action-icon">＋</span><span><b>Khách hàng</b><small>Mở danh sách</small></span><span class="quick-action-arrow">→</span></a>
      </nav>

      <c:if test="${not empty bannerUploadMessage}">
        <div class="alert alert-success">${bannerUploadMessage}</div>
      </c:if>
      <c:if test="${not empty bannerUploadError}">
        <div class="alert alert-error">${bannerUploadError}</div>
      </c:if>

      <div class="dashboard-banner-section">
        <div class="dashboard-banner-head">
          <div>
            <h2>Ảnh banner khuyến mãi</h2>
          </div>
          <form class="dashboard-banner-upload"
                action="${pageContext.request.contextPath}/dashboard"
                method="post"
                enctype="multipart/form-data">
            <input id="dashboardBannerFile"
                   name="bannerImage"
                   type="file"
                   accept="image/png,image/jpeg,image/webp,image/gif"
                   required>
            <select id="dashboardBannerTarget" name="replaceBannerTarget" class="dashboard-banner-select">
              <option value="">Thêm ảnh mới</option>
              <c:forEach var="imageName" items="${bannerEditableImages}">
                <option value="${imageName}">${imageName}</option>
              </c:forEach>
            </select>
            <button class="btn btn-add" type="submit">Lưu banner</button>
          </form>
        </div>

        <div class="dashboard-banner-carousel">
          <div id="dashboardBannerTrack" class="dashboard-banner-track">
            <c:forEach var="image" items="${promoBannerCarouselImages}">
              <figure class="dashboard-banner-slide">
                <img src="${pageContext.request.contextPath}${image}" alt="Ảnh banner khuyến mãi">
              </figure>
            </c:forEach>
          </div>
          <div id="dashboardBannerDots" class="dashboard-banner-dots" aria-label="Điều hướng banner khuyến mãi"></div>
        </div>
      </div>

      <nav class="dashboard-section-nav" aria-label="Điều hướng dashboard">
        <a href="#tongquan">Tổng quan</a><a href="#thongtin-sanpham">Sản phẩm</a><a href="#lichsugia">Lịch sử giá</a><a href="#doanhthu">Doanh thu</a>
      </nav>

      <div class="dashboard-cards" id="tongquan">
        <div class="card">
          <h3>Khách hàng</h3>
          <p class="card-number">${tongKhachHang}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/khachhang">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Nhân viên</h3>
          <p class="card-number">${tongNhanVien}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/nhanvien">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Tài khoản</h3>
          <p class="card-number">${tongTaiKhoan}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/taikhoan">Danh sách tài khoản</a>
        </div>
        <div class="card">
          <h3>Sản phẩm</h3>
          <p class="card-number">${tongSanPham}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/sanpham">Mở quản lý</a>
          <a class="card-link" href="${pageContext.request.contextPath}/sanpham?lowStock=1">
            Sắp hết hàng: ${tongSanPhamSapHet}
          </a>
        </div>
        <div class="card">
          <h3>Lịch sử giá</h3>
          <p class="card-number">${tongLichSuGia}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/lichsugiasanpham">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Khuyến mãi</h3>
          <p class="card-number">--</p>
          <a class="card-link" href="${pageContext.request.contextPath}/khuyenmai">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Hóa đơn</h3>
          <p class="card-number">${tongHoaDon}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/hoadon">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Đặt hàng</h3>
          <p class="card-number">${tongDatHang}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/dathang">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Đơn đang xử lý</h3>
          <p class="card-number">${tongDonDangXuLy}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/dathang">Theo dõi quy trình đơn</a>
        </div>
        <div class="card">
          <h3>Giỏ hàng</h3>
          <p class="card-number">${tongGioHang}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/giohang">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Tổng doanh thu</h3>
          <p class="card-number">${tongDoanhThu}</p>
          <a class="card-link" href="${pageContext.request.contextPath}/dashboard#doanhthu">Xem chi tiết</a>
        </div>
        <div class="card">
          <h3>Chi tiết hóa đơn</h3>
          <p class="card-number">--</p>
          <a class="card-link" href="${pageContext.request.contextPath}/chitiethoadon">Mở quản lý</a>
        </div>
        <div class="card">
          <h3>Chi tiết giỏ hàng</h3>
          <p class="card-number">--</p>
          <a class="card-link" href="${pageContext.request.contextPath}/chitietgiohang">Mở quản lý</a>
        </div>
      </div>

      <div class="dashboard-section-header" id="thongtin-sanpham">
        <h2>Thông tin sản phẩm</h2>
        <a class="btn btn-add" href="${pageContext.request.contextPath}/sanpham?action=add">
          + Thêm thông tin sản phẩm
        </a>
      </div>

      <div class="table-wrapper">
        <table class="data-table dashboard-product-table">
          <thead>
          <tr>
            <th>Mã SP</th>
            <th>Tên sản phẩm</th>
            <th>Đơn giá</th>
            <th>Thành phần</th>
            <th>Mô tả</th>
            <th class="text-center">Hành động</th>
          </tr>
          </thead>
          <tbody>
          <c:choose>
            <c:when test="${empty dsSanPhamDashboard}">
              <tr>
                <td colspan="6" class="text-center">Chưa có dữ liệu sản phẩm</td>
              </tr>
            </c:when>
            <c:otherwise>
              <c:forEach var="sp" items="${dsSanPhamDashboard}">
                <tr>
                  <td>${sp.maSP}</td>
                  <td>${sp.tenSP}</td>
                  <td>${empty sp.donGia ? 'Chưa cập nhật' : sp.donGia}</td>
                  <td class="dashboard-product-text">${empty sp.thanhPhan ? 'Chưa cập nhật' : sp.thanhPhan}</td>
                  <td class="dashboard-product-text">${empty sp.moTa ? 'Chưa cập nhật' : sp.moTa}</td>
                  <td class="text-center">
                    <a class="btn-action btn-edit"
                       href="${pageContext.request.contextPath}/sanpham?action=edit&id=${sp.maSP}">
                      Sửa
                    </a>
                  </td>
                </tr>
              </c:forEach>
            </c:otherwise>
          </c:choose>
          </tbody>
        </table>
      </div>

      <div class="dashboard-section-header" id="lichsugia">
        <h2>Lịch sử giá sản phẩm</h2>
        <a class="btn btn-add" href="${pageContext.request.contextPath}/lichsugiasanpham">
          Xem toàn bộ
        </a>
      </div>

      <div class="table-wrapper">
        <table class="data-table dashboard-product-table">
          <thead>
          <tr>
            <th>Mã SP</th>
            <th>Giá cũ</th>
            <th>Giá mới</th>
            <th>Ngày áp dụng</th>
            <th>Lý do</th>
            <th class="text-center">Hành động</th>
          </tr>
          </thead>
          <tbody>
          <c:choose>
            <c:when test="${empty dsLichSuGiaDashboard}">
              <tr>
                <td colspan="6" class="text-center">Chưa có dữ liệu lịch sử giá</td>
              </tr>
            </c:when>
            <c:otherwise>
              <c:forEach var="item" items="${dsLichSuGiaDashboard}">
                <tr>
                  <td>${item.maSP}</td>
                  <td>${item.giaCuText}</td>
                  <td>${item.giaMoiText}</td>
                  <td>${item.ngayApDungText}</td>
                  <td class="dashboard-product-text">${empty item.lyDo ? 'Không có lý do' : item.lyDo}</td>
                  <td class="text-center">
                    <a class="btn-action btn-edit"
                       href="${pageContext.request.contextPath}/lichsugiasanpham?action=edit&id=${item.maLSGia}">
                      Sửa
                    </a>
                    <a class="btn-action btn-delete"
                       href="${pageContext.request.contextPath}/lichsugiasanpham?action=delete&id=${item.maLSGia}"
                       onclick="return confirm('Bạn có chắc muốn xóa lịch sử giá ${item.maLSGia} không?');">
                      Xóa
                    </a>
                  </td>
                </tr>
              </c:forEach>
            </c:otherwise>
          </c:choose>
          </tbody>
        </table>
      </div>

      <div class="dashboard-section-header" id="doanhthu">
        <h2>Doanh thu theo tháng</h2>
      </div>

      <div class="revenue-view-controls" role="group" aria-label="Kiểu hiển thị doanh thu">
        <button type="button" class="is-active" data-revenue-view="chart" aria-pressed="true">▥ Biểu đồ</button>
        <button type="button" data-revenue-view="table" aria-pressed="false">☷ Bảng dữ liệu</button>
      </div>

      <div id="revenueInsights" class="revenue-insights" aria-live="polite"></div>
      <div id="revenueChart" class="revenue-chart" role="img" aria-label="Biểu đồ doanh thu theo tháng"></div>

      <div class="table-wrapper revenue-table-wrapper" hidden>
        <table class="data-table revenue-table">
          <thead>
          <tr>
            <th>Tháng</th>
            <th class="text-right">Doanh thu</th>
          </tr>
          </thead>
          <tbody>
          <c:choose>
            <c:when test="${empty doanhThuTheoThang}">
              <tr>
                <td colspan="2" class="text-center">Chưa có dữ liệu doanh thu theo tháng</td>
              </tr>
            </c:when>
            <c:otherwise>
              <c:forEach var="item" items="${doanhThuTheoThang}">
                <tr>
                  <td>${item.monthLabel}</td>
                  <td class="text-right">${item.revenueText}</td>
                </tr>
              </c:forEach>
            </c:otherwise>
          </c:choose>
          </tbody>
        </table>
      </div>

      <section class="dashboard-top-products-preview" aria-labelledby="dashboardTopProductsTitle">
        <div class="dashboard-top-products-heading">
          <div>
            <span class="dashboard-preview-eyebrow">BÁO CÁO MỞ RỘNG · GIAO DIỆN MẪU</span>
            <h2 id="dashboardTopProductsTitle">Món bán chạy</h2>
            <p>Khu vực xem nhanh các sản phẩm được gọi nhiều nhất.</p>
          </div>
          <span class="dashboard-preview-badge">Chưa kết nối dữ liệu</span>
        </div>
        <div class="dashboard-top-products-list" aria-label="Ví dụ hiển thị báo cáo món bán chạy">
          <div class="dashboard-top-product-row">
            <span class="dashboard-top-product-rank">01</span>
            <span class="dashboard-top-product-name">Cà phê sữa <small>Ví dụ minh họa</small></span>
            <span class="dashboard-top-product-bar"><i style="width: 88%"></i></span>
          </div>
          <div class="dashboard-top-product-row">
            <span class="dashboard-top-product-rank">02</span>
            <span class="dashboard-top-product-name">Trà sữa trân châu <small>Ví dụ minh họa</small></span>
            <span class="dashboard-top-product-bar"><i style="width: 68%"></i></span>
          </div>
          <div class="dashboard-top-product-row">
            <span class="dashboard-top-product-rank">03</span>
            <span class="dashboard-top-product-name">Sinh tố bơ <small>Ví dụ minh họa</small></span>
            <span class="dashboard-top-product-bar"><i style="width: 46%"></i></span>
          </div>
        </div>
        <p class="dashboard-preview-footnote">Tên món và thanh xếp hạng phía trên chỉ để xem trước giao diện.</p>
      </section>
    </div>
  </div>
</div>

<script>
  (function () {
    const chart = document.getElementById('revenueChart');
    const rows = Array.from(document.querySelectorAll('.revenue-table tbody tr'))
      .filter(function (row) { return row.cells.length > 1; })
      .map(function (row) {
        const amountText = row.cells[1].textContent.trim();
        const amount = Number(amountText.replace(/[^\d,-]/g, '').replace(/,/g, ''));
        return { label: row.cells[0].textContent.trim(), amount: amount, display: amountText };
      })
      .filter(function (item) { return item.label && Number.isFinite(item.amount); });

    if (!chart || !rows.length) {
      if (chart) chart.hidden = true;
      return;
    }

    const max = Math.max.apply(null, rows.map(function (item) { return item.amount; })) || 1;
    const total = rows.reduce(function (sum, item) { return sum + item.amount; }, 0);
    const peak = rows.reduce(function (best, item) { return item.amount > best.amount ? item : best; }, rows[0]);
    const average = total / rows.length;
    const money = function (value) { return new Intl.NumberFormat('vi-VN').format(Math.round(value)) + ' đ'; };
    const insights = document.getElementById('revenueInsights');
    if (insights) {
      insights.innerHTML = [
        ['TỔNG DOANH THU HIỂN THỊ', money(total)],
        ['TRUNG BÌNH MỖI THÁNG', money(average)],
        ['THÁNG CAO NHẤT', peak.label + ' · ' + money(peak.amount)]
      ].map(function (item) { return '<article class="revenue-insight"><span>' + item[0] + '</span><strong>' + item[1] + '</strong></article>'; }).join('');
    }
    chart.innerHTML = '<div class="revenue-chart-grid" aria-hidden="true"></div>' + rows.map(function (item) {
      const height = Math.max(5, Math.round(item.amount / max * 100));
      return '<div class="revenue-chart-column" title="' + item.label + ': ' + item.display.replace(/&/g, '&amp;').replace(/</g, '&lt;') + '">' +
        '<span class="revenue-chart-value">' + item.display + '</span>' +
        '<div class="revenue-chart-bar-wrap"><span class="revenue-chart-bar" style="height:' + height + '%"></span></div>' +
        '<span class="revenue-chart-label">' + item.label + '</span></div>';
    }).join('');
  }());
</script>

<script>
  (function () {
    const controls = document.querySelectorAll('[data-revenue-view]');
    const chart = document.getElementById('revenueChart');
    const table = document.querySelector('.revenue-table-wrapper');
    controls.forEach(function (button) {
      button.addEventListener('click', function () {
        const showChart = button.dataset.revenueView === 'chart';
        chart.hidden = !showChart;
        table.hidden = showChart;
        controls.forEach(function (item) {
          const active = item === button;
          item.classList.toggle('is-active', active);
          item.setAttribute('aria-pressed', active ? 'true' : 'false');
        });
      });
    });
  }());
</script>

<script>
  (function () {
    const track = document.getElementById('dashboardBannerTrack');
    const dots = document.getElementById('dashboardBannerDots');

    if (!track || !dots) {
      return;
    }

    const slides = Array.from(track.querySelectorAll('.dashboard-banner-slide'));
    if (slides.length === 0) {
      return;
    }

    function getPageSize() {
      return window.matchMedia('(max-width: 768px)').matches ? 1 : 2;
    }

    function getPageCount() {
      return Math.max(1, Math.ceil(slides.length / getPageSize()));
    }

    function getStep() {
      const first = slides[0];
      const slideWidth = first ? first.getBoundingClientRect().width : track.clientWidth;
      const gap = parseFloat(window.getComputedStyle(track).columnGap || window.getComputedStyle(track).gap || '0') || 0;
      const pageSize = getPageSize();
      return slideWidth * pageSize + gap * Math.max(0, pageSize - 1);
    }

    function getPageIndex() {
      const step = getStep();
      if (!step) {
        return 0;
      }

      return Math.round(track.scrollLeft / step);
    }

    function renderDots() {
      const pageCount = getPageCount();
      dots.innerHTML = '';

      for (let pageIndex = 0; pageIndex < pageCount; pageIndex++) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'dashboard-banner-dot';
        button.dataset.carouselPage = String(pageIndex);
        button.setAttribute('aria-label', 'Chuyển tới cụm ảnh ' + (pageIndex + 1));
        dots.appendChild(button);
      }
    }

    function updateDots() {
      const buttons = Array.from(dots.querySelectorAll('.dashboard-banner-dot'));
      if (buttons.length === 0) {
        return;
      }

      const activePage = Math.min(buttons.length - 1, getPageIndex());
      buttons.forEach(function (button, pageIndex) {
        button.classList.toggle('is-active', pageIndex === activePage);
        button.setAttribute('aria-current', pageIndex === activePage ? 'true' : 'false');
      });
    }

    function goToPage(pageIndex) {
      const pageCount = getPageCount();
      if (!pageCount) {
        return;
      }

      const targetPage = Math.max(0, Math.min(pageIndex, pageCount - 1));
      track.scrollTo({ left: targetPage * getStep(), behavior: 'smooth' });
      window.setTimeout(updateDots, 220);
    }

    dots.addEventListener('click', function (event) {
      const button = event.target.closest('button[data-carousel-page]');
      if (!button) {
        return;
      }

      const pageIndex = parseInt(button.dataset.carouselPage, 10);
      if (Number.isNaN(pageIndex)) {
        return;
      }

      goToPage(pageIndex);
    });

    track.addEventListener('scroll', function () {
      window.requestAnimationFrame(updateDots);
    }, { passive: true });

    window.addEventListener('resize', function () {
      renderDots();
      updateDots();
    });

    renderDots();
    updateDots();
  }());
</script>

</body>
</html>
