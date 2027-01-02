import { Link } from "react-router-dom";
import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

function AboutPage() {
  const sections: InfoSection[] = [
    {
      title: "Giới thiệu cửa hàng Góc Bút",
      content: (
        <>
          <p>
            <strong>{STORE_INFO.brandName}</strong> là cửa hàng văn phòng phẩm
            trực tuyến tập trung vào trải nghiệm chọn mua gọn gàng, minh bạch
            giá bán và quy cách đóng gói cho từng sản phẩm.
          </p>
          <p>
            Mỗi mặt hàng trên website đều công bố rõ đơn vị bán (cây, bộ,
            quyển, xấp, ram, cái, hộp, chiếc), quy cách chi tiết, mức giảm giá
            trực tiếp bằng VNĐ và tình trạng tồn kho thực tế.
          </p>
        </>
      ),
    },
    {
      title: "Đối tượng khách hàng phục vụ",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            <strong>Học sinh, sinh viên:</strong> Bút viết, tập vở, sổ tay,
            giấy ghi chú và dụng cụ học tập hằng ngày.
          </li>
          <li>
            <strong>Nhân viên văn phòng:</strong> Giấy in A4, kẹp giấy, dập
            ghim, bìa trình ký và dụng cụ sắp xếp bàn làm việc.
          </li>
          <li>
            <strong>Nhóm làm việc &amp; văn phòng nhỏ:</strong> Bìa hồ sơ, hộp
            lưu trữ tài liệu, bộ hộp bút và vật tư văn phòng theo đơn vị rõ
            ràng.
          </li>
        </ul>
      ),
    },
    {
      title: "Các nhóm sản phẩm kinh doanh",
      content: (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
          {[
            {
              name: "Bút viết",
              slug: "but-viet",
              desc: "Bút gel, bút bi, bút chì, bút xóa, bút nhớ dòng và bút lông bảng.",
            },
            {
              name: "Sổ tay và giấy",
              slug: "so-tay-va-giay",
              desc: "Sổ lò xo, sổ bìa da, tập học sinh, giấy ghi chú và giấy in A4.",
            },
            {
              name: "Dụng cụ văn phòng",
              slug: "dung-cu-van-phong",
              desc: "Dập ghim, kim bấm, kéo, thước kẻ, băng keo, kẹp bướm và dao rọc giấy.",
            },
            {
              name: "Bìa hồ sơ và lưu trữ",
              slug: "bia-ho-so-va-luu-tru",
              desc: "Bìa nút, bìa lá, bìa còng, bìa nhiều ngăn, khay và hộp lưu trữ tài liệu.",
            },
          ].map((cat) => (
            <Link
              key={cat.slug}
              to={`/products/${cat.slug}`}
              className="block p-4 rounded-sm border border-gray-200 hover:border-[#C62028] transition-colors"
            >
              <p className="font-bold text-gray-900">{cat.name}</p>
              <p className="text-xs text-gray-600 mt-1">{cat.desc}</p>
            </Link>
          ))}
        </div>
      ),
    },
    {
      title: "Giá trị và định hướng phục vụ",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            <strong>Giá bán minh bạch:</strong> Giá gốc, số tiền giảm và giá
            thực bán được đồng bộ trực tiếp từ hệ thống, không phát sinh phụ phí
            ẩn trong quá trình đặt hàng.
          </li>
          <li>
            <strong>Tồn kho trung thực:</strong> Hệ thống hiển thị rõ sản phẩm
            còn hàng hoặc hết hàng, kiểm soát số lượng mua hợp lý từ 1 đến 15
            đơn vị cho mỗi mặt hàng.
          </li>
          <li>
            <strong>Quy trình xử lý rõ ràng:</strong> Khách hàng theo dõi được
            trạng thái đơn hàng từ lúc đặt đến khi giao thành công và được hỗ
            trợ giải quyết khi có sai sót.
          </li>
        </ul>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Giới thiệu"
      title="Giới thiệu về Góc Bút"
      subtitle="Cửa hàng văn phòng phẩm trực tuyến hướng đến sự minh bạch về quy cách, giá bán và trải nghiệm mua sắm thuận tiện."
      sections={sections}
    />
  );
}

export default AboutPage;
