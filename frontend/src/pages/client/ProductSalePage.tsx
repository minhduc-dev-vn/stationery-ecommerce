import LayoutPage from "../../components/client/layout/LayoutPage";
import ProductCatalog from "../../components/client/product/ProductCatalog";

function ProductSalePage() {
  return (
    <LayoutPage>
      <ProductCatalog discountedOnly />
    </LayoutPage>
  );
}

export default ProductSalePage;
