import { useState } from "react";
import { clientApi } from "../../api/httpClient";

export interface MomoCreateResponse {
  payUrl?: string;
  qrCodeUrl?: string;
  resultCode?: number;
  message?: string;
}

export default function usePaymentMomo() {
  const [isLoading, setIsLoading] = useState(false);

  const createPaymentMomo = async (
    orderCode: string
  ): Promise<MomoCreateResponse | undefined> => {
    if (!orderCode) {
      return undefined;
    }
    setIsLoading(true);
    try {
      const res = await clientApi.post<MomoCreateResponse>(
        `/api/payment/momo/qr/${encodeURIComponent(orderCode)}`
      );
      return res.data;
    } finally {
      setIsLoading(false);
    }
  };

  return { createPaymentMomo, isLoading };
}
