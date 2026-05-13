package com.re.exercise_02;

import org.hibernate.Session;
import org.hibernate.Transaction;

public class InventoryManagement {

    public void cancelOrder(Long orderId) {
        Session session = null;
        Transaction transaction = null;

        try {
            // Mở session (Giả sử HibernateUtils đã tồn tại)
            session = HibernateUtils.getSessionFactory().openSession();
            
            // Khởi tạo Transaction ở đây
            transaction = session.beginTransaction();

            Order order = session.get(Order.class, orderId);
            if (order == null) {
                throw new Exception("Đơn hàng không tồn tại!");
            }

            // Bước 1: Hủy đơn hàng
            order.setStatus("CANCELLED");
            session.update(order);

            // Bước 2: Hoàn kho (Giả sử đơn hàng có 1 sản phẩm chính)
            Product product = session.get(Product.class, order.getProductId());
            if (product == null) {
                throw new Exception("Sản phẩm không tồn tại để hoàn kho!");
            }
            product.setStock(product.getStock() + order.getQuantity());
            session.update(product);

            // Xác nhận hoàn tất tất cả các bước trên
            transaction.commit();
            System.out.println("Hủy đơn hàng và hoàn kho thành công!");
            
        } catch (Exception e) {
            // Xử lý để khôi phục dữ liệu nếu bước "Hoàn kho" thất bại
            if (transaction != null) {
                transaction.rollback();
                System.out.println("Giao dịch thất bại, dữ liệu đã được khôi phục (Rollback).");
            }
            System.out.println("Lỗi: " + e.getMessage());
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
}

/*
PHẦN 1 - PHÂN TÍCH

Tại sao nếu không có Transaction, khi bước "Hoàn kho" bị lỗi (ví dụ: order.getProductId() trả về null), đơn hàng vẫn bị đổi trạng thái thành "CANCELLED"?
- Khi không sử dụng Transaction, hệ thống có thể hoạt động ở chế độ "auto-commit" hoặc các câu lệnh update trước đó khi flush xuống database đã được lưu lại. 
- Khi bước 1 chạy xong, đơn hàng đổi trạng thái thành CANCELLED trong database. 
- Đến bước 2, nếu gặp lỗi (như NullPointerException do lấy product thất bại), hệ thống sẽ ném ra Exception và nhảy vào khối catch. Bởi vì không có cơ chế hoàn tác (rollback), thay đổi ở bước 1 bị ghi nhận vĩnh viễn dù quy trình chưa hoàn tất.

Điều này gây thiệt hại gì cho kho hàng?
- Đơn hàng bị đánh dấu là "Đã hủy" (khách hàng không nhận hàng, có thể đã được hoàn tiền).
- Tuy nhiên, số lượng sản phẩm không được cộng trả lại vào hệ thống kho hàng (Product Stock).
- Hậu quả: Dẫn đến tình trạng "thất thoát ảo" trong kho. Sản phẩm thực tế còn nhưng hệ thống ghi nhận đã hết, làm mất cơ hội bán hàng cho người khác, suy giảm doanh thu và làm sai lệch số liệu tồn kho.
*/
