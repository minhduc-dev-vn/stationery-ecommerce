import Image from "../../Image";
function ServiceFeature() {
  const services = [
    {
      img: "/assets/service1.png",
      title: "Hỗ trợ đổi trả theo chính sách",
    },
    {
      img: "/assets/service2.png",
      title: "Giá bán & quy cách minh bạch",
    },
    {
      img: "/assets/service3.png",
      title: "Hỗ trợ giao hàng tận nơi",
    },
    {
      img: "/assets/service4.png",
      title: "Thanh toán khi nhận hàng (COD)",
    },
  ];
  return (
    <section className="px-[15px] bg-[#C62028]">
      <div className="mx-auto max-w-[1200px] w-full text-white py-4">
        <div className="gap-y-[25px] grid grid-cols-2 lg:grid-cols-4 lg:gap-[15px]">
          {services.map((service, index) => (
            <div
              key={index}
              className="flex flex-col items-center text-center xl:flex-row xl:text-start gap-2.5"
            >
              <Image
                source={service.img}
                alt={""}
                className={"w-[40px]"}
                loading="eager"
              />
              <div>
                <p className="font-medium">{service.title}</p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}

export default ServiceFeature;
