import { memo } from "react";

type Props = {
  array: {
    title: string;
    number: number | string;
    subtitle?: string;
    icon1: React.ReactNode;
  }[];
};

function StaticCard({ array }: Props) {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 sm:gap-5 lg:grid-cols-4 lg:gap-6">
      {array.map((item, index) => (
        <div
          key={index}
          title={item.subtitle}
          className="relative break-words rounded-lg border border-gray-200 min-h-[112px] py-4 flex items-center justify-between gap-3 px-4 bg-white"
        >
          <div className="space-y-1.5 min-w-0">
            <h5 className="font-medium text-sm text-gray-600">{item.title}</h5>
            <h4 className="font-bold text-xl text-gray-900">{item.number}</h4>
            {item.subtitle && (
              <p className="text-[0.72rem] text-gray-400 leading-snug">
                {item.subtitle}
              </p>
            )}
          </div>

          <div className="w-12 h-12 bg-[#F1F4F9] flex justify-center items-center rounded-full shrink-0 text-[#4a4d55]">
            {item.icon1}
          </div>
        </div>
      ))}
    </div>
  );
}

export default memo(StaticCard);
