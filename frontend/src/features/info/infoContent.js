/**
 * Nội dung các trang hướng dẫn, hỗ trợ và chính sách. Chỉ mô tả cách hệ thống thực sự hoạt động
 * (COD/SePay, trạng thái đơn, theo dõi có đồng ý cookie...), không đưa thông tin cửa hàng giả.
 */
export const INFO_PAGES = {
  guides: {
    title: "Hướng dẫn build PC",
    intro: "Ba cách chọn cấu hình trên Smart PC Builder và những điểm hệ thống kiểm tra giúp bạn.",
    sections: [
      {
        heading: "1. Chọn cách build",
        items: [
          "Build PC thủ công: chọn từng linh kiện theo danh mục (CPU, mainboard, RAM, VGA, ổ cứng, nguồn, vỏ, tản nhiệt).",
          "Hướng dẫn từng bước (Guided Form): nhập ngân sách, nhu cầu và ưu tiên, hệ thống gợi ý bộ lọc phù hợp.",
          "Build with AI: mô tả nhu cầu bằng lời, ví dụ “PC chơi game 1440p khoảng 30 triệu”. AI chỉ trích xuất yêu cầu; cấu hình được ghép từ sản phẩm đang bán và còn hàng.",
          "PC lắp sẵn: chọn combo cửa hàng chuẩn bị sẵn theo nhu cầu và thêm cả bộ vào giỏ.",
        ],
      },
      {
        heading: "2. Hệ thống kiểm tra những gì",
        items: [
          "Socket CPU khớp với mainboard.",
          "Loại RAM (DDR4/DDR5) khớp với mainboard.",
          "Công suất nguồn so với mức tiêu thụ ước tính của CPU và VGA (có hệ số an toàn).",
          "Thiếu dữ liệu kỹ thuật thì kết quả ghi “chưa xác minh”, hệ thống không khẳng định là tương thích.",
          "Cảnh báo không chặn việc lưu build hay thêm vào giỏ: bạn vẫn quyết định cuối cùng.",
        ],
      },
      {
        heading: "3. Trước khi thanh toán",
        items: [
          "Giá và tồn kho được kiểm tra lại ngay trước khi đặt hàng. Nếu có thay đổi, bạn sẽ thấy tổng tiền mới để xác nhận lại.",
          "Lưu build vào tài khoản để mở lại, đổi tên hoặc sửa sau.",
        ],
      },
    ],
    actions: [
      ["Build PC thủ công", "/builder"],
      ["Build with AI", "/builder/ai"],
    ],
  },
  "shipping-policy": {
    title: "Chính sách giao hàng",
    sections: [
      {
        heading: "Quy trình",
        items: [
          "Sau khi đơn được xác nhận, cửa hàng chuẩn bị hàng (Đang xử lý) rồi bàn giao cho đơn vị vận chuyển kèm mã vận đơn (Chờ lấy hàng).",
          "Bạn theo dõi trạng thái và mã vận đơn tại Tài khoản → Đơn hàng.",
          "Khi nhận hàng, hãy bấm “Đã nhận hàng”. Nếu không xác nhận, đơn tự hoàn tất sau 7 ngày kể từ khi giao thành công.",
        ],
      },
      {
        heading: "Giao không thành công",
        items: [
          "Đơn vị vận chuyển có thể giao lại. Nếu đơn bị hoàn về cửa hàng, hàng được nhập lại kho.",
          "Đơn đã thanh toán qua SePay mà bị hoàn sẽ được chuyển sang chờ hoàn tiền.",
        ],
      },
    ],
  },
  payment: {
    title: "Thanh toán",
    sections: [
      {
        heading: "Phương thức",
        items: [
          "Thanh toán khi nhận hàng (COD): đơn được xác nhận ngay khi đặt.",
          "SePay: bạn được chuyển sang trang thanh toán của SePay. Hàng được giữ 15 phút; quá thời gian chưa thanh toán thì đơn tự hủy và trả hàng về kho.",
          "Đơn chỉ được xác nhận khi cửa hàng nhận được thông báo thanh toán từ SePay, không dựa vào trang chuyển hướng.",
          "Cửa hàng không lưu thông tin thẻ của bạn.",
        ],
      },
    ],
  },
  returns: {
    title: "Hủy đơn & đổi trả",
    sections: [
      {
        heading: "Hủy đơn",
        items: [
          "Đơn SePay chưa thanh toán: hủy ngay trong trang chi tiết đơn.",
          "Đơn COD hoặc đã thanh toán: gửi yêu cầu hủy khi đơn chưa bàn giao cho vận chuyển; nhân viên sẽ duyệt.",
          "Đơn đã bàn giao vận chuyển thì không hủy được.",
        ],
      },
      {
        heading: "Hoàn tiền",
        items: ["Đơn đã thanh toán bị hủy hoặc hoàn về được chuyển sang chờ hoàn tiền; nhân viên hoàn tiền và ghi lại mã giao dịch."],
      },
    ],
  },
  warranty: {
    title: "Bảo hành",
    sections: [
      {
        heading: "Thông tin",
        items: [
          "Sản phẩm được bảo hành theo chính sách của hãng sản xuất.",
          "Khi cần hỗ trợ, hãy chuẩn bị mã đơn hàng (xem tại Tài khoản → Đơn hàng) và liên hệ cửa hàng.",
          "Tra cứu bảo hành trực tuyến chưa có trên hệ thống.",
        ],
      },
    ],
    actions: [["Xem đơn hàng của tôi", "/account/orders"]],
  },
  privacy: {
    title: "Quyền riêng tư",
    sections: [
      {
        heading: "Dữ liệu được ghi nhận",
        items: [
          "Lượt xem sản phẩm chỉ được ghi khi bạn đồng ý cookie; dùng để gợi ý sản phẩm phù hợp.",
          "Email gợi ý, giảm giá và hàng về chỉ gửi khi bạn bật nhận thông báo, và luôn do nhân viên duyệt trước khi gửi.",
          "Mỗi email có liên kết hủy đăng ký một chạm; bạn cũng có thể tắt ở Tài khoản → Hồ sơ.",
          "Mật khẩu được lưu dạng băm (BCrypt), không lưu mật khẩu gốc.",
        ],
      },
    ],
  },
  about: {
    title: "Giới thiệu Smart PC Builder",
    intro:
      "Smart PC Builder là cửa hàng linh kiện máy tính trực tuyến kết hợp công cụ build PC: kiểm tra tương thích, gợi ý cấu hình bằng AI và mua trọn bộ trong một lần thanh toán. Đây là sản phẩm của đồ án môn Công nghệ phần mềm.",
    sections: [],
    actions: [["Bắt đầu build", "/builder"]],
  },
  contact: {
    title: "Liên hệ & hỗ trợ",
    sections: [
      {
        heading: "Câu hỏi thường gặp",
        items: [
          "Theo dõi đơn hàng: Tài khoản → Đơn hàng.",
          "Đổi địa chỉ, số điện thoại, mật khẩu: Tài khoản → Hồ sơ / Địa chỉ / Bảo mật.",
          "Cấu hình báo cảnh báo tương thích: xem mục Hướng dẫn build PC để hiểu từng cảnh báo.",
        ],
      },
    ],
    actions: [
      ["Hướng dẫn build PC", "/guides"],
      ["Chính sách giao hàng", "/shipping-policy"],
    ],
  },
};
