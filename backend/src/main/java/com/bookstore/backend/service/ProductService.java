package com.bookstore.backend.service;

import com.bookstore.backend.dto.BrandDTO;
import com.bookstore.backend.dto.CategoryDTO;
import com.bookstore.backend.dto.ProductDTO;
import com.bookstore.backend.dto.ProductDetailDTO;
import com.bookstore.backend.dto.ProductImageDTO;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderDetailRepository;
import com.bookstore.backend.repository.ProductImageRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.utils.SlugUtil;
import jakarta.persistence.EntityNotFoundException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductService {

  public static final Set<String> ALLOWED_SALE_UNITS =
      Set.of("cây", "bộ", "quyển", "xấp", "ram", "cái", "hộp", "chiếc");

  private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
  private static final Set<String> ALLOWED_MIME_TYPES =
      Set.of("image/jpeg", "image/png", "image/webp");
  private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
  private static final int MAX_IMAGE_WIDTH = 4096;
  private static final int MAX_IMAGE_HEIGHT = 4096;
  private static final long MAX_IMAGE_PIXELS = 16_777_216L;
  private static final int MAX_NAME_LENGTH = 100;
  private static final int MAX_SLUG_LENGTH = 255;
  private static final int MAX_SPECIFICATION_LENGTH = 255;
  private static final int MAX_ADMIN_LIMIT = 100;
  public static final int MAX_STOCK = 1_000_000;
  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Comparator<ProductImage> IMAGE_COMPARATOR =
      Comparator.comparing(
              ProductImage::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
          .thenComparing(ProductImage::getId, Comparator.nullsLast(Comparator.naturalOrder()));
  private static final Pattern PACKAGING_NUMBER_PATTERN =
      Pattern.compile("\\d+(?:\\.\\d{3})*(?:,\\d+)?|\\d+(?:\\.\\d+)?");

  @Value("${app.upload-dir:uploads}")
  private String uploadDir = "uploads";

  private final ProductRepository productRepository;
  private final ProductImageRepository productImageRepository;
  private final OrderDetailRepository orderDetailRepository;
  private final CartItemRepository cartItemRepository;
  private final CategoryRepository categoryRepository;
  private final BrandRepository brandRepository;

  public ProductService(
      ProductRepository productRepository,
      ProductImageRepository productImageRepository,
      OrderDetailRepository orderDetailRepository,
      CartItemRepository cartItemRepository,
      CategoryRepository categoryRepository,
      BrandRepository brandRepository) {
    this.productRepository = productRepository;
    this.productImageRepository = productImageRepository;
    this.orderDetailRepository = orderDetailRepository;
    this.cartItemRepository = cartItemRepository;
    this.categoryRepository = categoryRepository;
    this.brandRepository = brandRepository;
  }

  void setUploadDir(String uploadDir) {
    this.uploadDir = uploadDir;
  }

  private Path getUploadRootPath() {
    String dir = (uploadDir != null && !uploadDir.isBlank()) ? uploadDir : "uploads";
    return Paths.get(dir).toAbsolutePath().normalize();
  }

  private Path resolveStoredImagePath(String imageUrl) {
    if (imageUrl == null || imageUrl.isBlank()) {
      throw new IllegalArgumentException("Đường dẫn hình ảnh không hợp lệ");
    }

    String normalizedUrl = imageUrl.replace("\\", "/").trim();
    String relative;
    if (normalizedUrl.startsWith("/uploads/")) {
      relative = normalizedUrl.substring("/uploads/".length());
    } else if (normalizedUrl.startsWith("uploads/")) {
      relative = normalizedUrl.substring("uploads/".length());
    } else {
      relative = normalizedUrl.startsWith("/") ? normalizedUrl.substring(1) : normalizedUrl;
    }

    Path uploadRoot = getUploadRootPath();
    Path resolved = uploadRoot.resolve(relative).normalize();
    if (!resolved.startsWith(uploadRoot)) {
      throw new IllegalArgumentException("Đường dẫn hình ảnh không hợp lệ");
    }
    return resolved;
  }

  private List<ProductImageDTO> mapImages(List<ProductImage> images) {
    if (images == null || images.isEmpty()) {
      return Collections.emptyList();
    }
    return images.stream()
        .sorted(IMAGE_COMPARATOR)
        .map(
            img ->
                new ProductImageDTO(
                    img.getId(),
                    img.getImage(),
                    img.getCreatedAt() != null
                        ? img.getCreatedAt().format(DATE_TIME_FORMATTER)
                        : null))
        .collect(Collectors.toList());
  }

  private ProductDTO convertToDTO(Product product) {
    ProductDTO dto = new ProductDTO();
    dto.setId(product.getId());
    dto.setName(product.getName());
    dto.setSlug(product.getSlug());
    dto.setSaleUnit(product.getSaleUnit());
    dto.setSpecification(product.getSpecification());
    dto.setPrice(product.getPrice() != null ? product.getPrice() : 0L);
    dto.setDiscount(product.getDiscount() != null ? product.getDiscount() : 0L);
    dto.setStock(product.getStock() != null ? product.getStock() : 0);
    dto.setStatus(product.getStatus() != null ? product.getStatus() : 0);
    dto.setCreatedAt(
        product.getCreatedAt() != null ? product.getCreatedAt().format(DATE_TIME_FORMATTER) : null);

    if (product.getBrand() != null) {
      dto.setBrand(
          new BrandDTO(
              product.getBrand().getId(),
              product.getBrand().getName(),
              product.getBrand().getSlug()));
    }

    if (product.getCategory() != null) {
      dto.setCategory(
          new CategoryDTO(
              product.getCategory().getId(),
              product.getCategory().getName(),
              product.getCategory().getSlug()));
    }

    dto.setImages(mapImages(product.getImages()));

    Long totalSold = orderDetailRepository.findTotalSoldByProduct(product.getId());
    dto.setTotalSold(totalSold != null ? totalSold : 0L);

    return dto;
  }

  private ProductDetailDTO convertToDetailDTO(Product product, List<ProductImage> images) {
    BrandDTO brandDTO = null;
    if (product.getBrand() != null) {
      brandDTO =
          new BrandDTO(
              product.getBrand().getId(),
              product.getBrand().getName(),
              product.getBrand().getSlug());
    }

    CategoryDTO categoryDTO = null;
    if (product.getCategory() != null) {
      categoryDTO =
          new CategoryDTO(
              product.getCategory().getId(),
              product.getCategory().getName(),
              product.getCategory().getSlug());
    }

    return new ProductDetailDTO(
        product.getId(),
        product.getName(),
        product.getSlug(),
        product.getSaleUnit(),
        product.getSpecification(),
        product.getDescription(),
        product.getPrice(),
        product.getDiscount(),
        product.getStock(),
        product.getStatus(),
        product.getCreatedAt() != null ? product.getCreatedAt().format(DATE_TIME_FORMATTER) : null,
        brandDTO,
        categoryDTO,
        mapImages(images));
  }

  private List<String> extractPackagingNumbers(String specification) {
    if (specification == null || specification.isBlank()) {
      return Collections.emptyList();
    }
    List<String> numbers = new ArrayList<>();
    Matcher matcher = PACKAGING_NUMBER_PATTERN.matcher(specification.trim());
    while (matcher.find()) {
      String normalized =
          matcher.group().replaceAll("(?<=\\d)\\.(?=\\d{3}(?!\\d))", "").replace(',', '.');
      numbers.add(normalized);
    }
    return numbers;
  }

  private String normalizeSingleLine(String raw) {
    if (raw == null) {
      return "";
    }
    return raw.trim().replaceAll("\\s+", " ");
  }

  private void validateProductFields(Product product, boolean requireStock) {
    if (product == null) {
      throw new IllegalArgumentException("Thông tin sản phẩm không hợp lệ");
    }

    String normalizedName = normalizeSingleLine(product.getName());
    if (normalizedName.isEmpty()) {
      throw new IllegalArgumentException("Tên sản phẩm không được để trống");
    }
    if (normalizedName.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Tên sản phẩm không được vượt quá " + MAX_NAME_LENGTH + " ký tự");
    }

    String slug = SlugUtil.toSlug(normalizedName);
    if (slug == null || slug.isBlank()) {
      throw new IllegalArgumentException("Tên sản phẩm phải chứa ít nhất một chữ cái hoặc chữ số");
    }
    if (slug.length() > MAX_SLUG_LENGTH) {
      throw new IllegalArgumentException(
          "Tên sản phẩm tạo đường dẫn vượt quá " + MAX_SLUG_LENGTH + " ký tự");
    }

    if (product.getSaleUnit() == null
        || product.getSaleUnit().isBlank()
        || !ALLOWED_SALE_UNITS.contains(product.getSaleUnit().trim())) {
      throw new IllegalArgumentException(
          "Đơn vị bán không hợp lệ (chỉ chấp nhận: cây, bộ, quyển, xấp, ram, cái, hộp, chiếc)");
    }

    String normalizedSpec = normalizeSingleLine(product.getSpecification());
    if (normalizedSpec.isEmpty()) {
      throw new IllegalArgumentException("Quy cách sản phẩm không được để trống");
    }
    if (normalizedSpec.length() > MAX_SPECIFICATION_LENGTH) {
      throw new IllegalArgumentException(
          "Quy cách sản phẩm không được vượt quá " + MAX_SPECIFICATION_LENGTH + " ký tự");
    }

    if (product.getDescription() == null) {
      throw new IllegalArgumentException("Mô tả sản phẩm không được để trống");
    }

    if (product.getPrice() == null || product.getPrice() <= 0) {
      throw new IllegalArgumentException("Giá bán phải lớn hơn 0");
    }

    Long discount = product.getDiscount() != null ? product.getDiscount() : 0L;
    if (discount < 0) {
      throw new IllegalArgumentException("Số tiền giảm phải lớn hơn hoặc bằng 0");
    }
    if (discount > product.getPrice()) {
      throw new IllegalArgumentException("Số tiền giảm không được lớn hơn giá bán");
    }

    if (requireStock) {
      if (product.getStock() == null || product.getStock() < 0) {
        throw new IllegalArgumentException("Số lượng hiện có phải lớn hơn hoặc bằng 0");
      }
      if (product.getStock() > MAX_STOCK) {
        throw new IllegalArgumentException("Số lượng tồn kho không được vượt quá 1.000.000");
      }
    } else if (product.getStock() != null) {
      if (product.getStock() < 0) {
        throw new IllegalArgumentException("Số lượng hiện có phải lớn hơn hoặc bằng 0");
      }
      if (product.getStock() > MAX_STOCK) {
        throw new IllegalArgumentException("Số lượng tồn kho không được vượt quá 1.000.000");
      }
    }

    if (product.getStatus() != null && product.getStatus() != 0 && product.getStatus() != 1) {
      throw new IllegalArgumentException("Trạng thái sản phẩm không hợp lệ");
    }
  }

  private boolean matchesImageSignature(byte[] header, int bytesRead, String extension) {
    if ("jpg".equals(extension) || "jpeg".equals(extension)) {
      return bytesRead >= 3
          && (header[0] & 0xFF) == 0xFF
          && (header[1] & 0xFF) == 0xD8
          && (header[2] & 0xFF) == 0xFF;
    }
    if ("png".equals(extension)) {
      return bytesRead >= 8
          && (header[0] & 0xFF) == 0x89
          && header[1] == 'P'
          && header[2] == 'N'
          && header[3] == 'G'
          && (header[4] & 0xFF) == 0x0D
          && (header[5] & 0xFF) == 0x0A
          && (header[6] & 0xFF) == 0x1A
          && (header[7] & 0xFF) == 0x0A;
    }
    if ("webp".equals(extension)) {
      return bytesRead >= 12
          && header[0] == 'R'
          && header[1] == 'I'
          && header[2] == 'F'
          && header[3] == 'F'
          && header[8] == 'W'
          && header[9] == 'E'
          && header[10] == 'B'
          && header[11] == 'P';
    }
    return false;
  }

  private boolean isExtensionMatchingMime(String extension, String contentType) {
    if ("jpg".equals(extension) || "jpeg".equals(extension)) {
      return "image/jpeg".equals(contentType);
    }
    if ("png".equals(extension)) {
      return "image/png".equals(contentType);
    }
    if ("webp".equals(extension)) {
      return "image/webp".equals(contentType);
    }
    return false;
  }

  private String validateImageFileAndGetExtension(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("File hình ảnh không hợp lệ");
    }

    if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
      throw new IllegalArgumentException("Dung lượng mỗi hình ảnh không được vượt quá 5MB");
    }

    String originalName = file.getOriginalFilename();
    if (originalName == null || originalName.isBlank()) {
      throw new IllegalArgumentException("Tên file hình không hợp lệ");
    }

    String extension = "";
    if (originalName.contains(".")) {
      extension = originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();
    }

    if (!ALLOWED_EXTENSIONS.contains(extension)) {
      throw new IllegalArgumentException("Chỉ cho phép hình JPG, PNG hoặc WEBP");
    }

    String contentType = file.getContentType();
    if (contentType == null
        || !ALLOWED_MIME_TYPES.contains(contentType)
        || !isExtensionMatchingMime(extension, contentType)) {
      throw new IllegalArgumentException("Chỉ cho phép hình JPG, PNG hoặc WEBP " + contentType);
    }

    // Kiểm tra chữ ký nội dung thực tế (magic bytes) để chặn file giả mạo đuôi/MIME
    try (InputStream inputStream = file.getInputStream()) {
      if (inputStream == null) {
        throw new IllegalArgumentException(
            "Nội dung file không phải hình ảnh hợp lệ (JPG, PNG hoặc WEBP)");
      }
      byte[] header = new byte[12];
      int totalRead = 0;
      while (totalRead < header.length) {
        int read = inputStream.read(header, totalRead, header.length - totalRead);
        if (read == -1) {
          break;
        }
        totalRead += read;
      }
      if (!matchesImageSignature(header, totalRead, extension)) {
        throw new IllegalArgumentException(
            "Nội dung file không phải hình ảnh hợp lệ (JPG, PNG hoặc WEBP)");
      }
    } catch (IOException e) {
      throw new IllegalArgumentException("Không thể đọc nội dung file hình ảnh");
    }

    // Kiểm tra kích thước pixel trước khi giải mã và giải mã thực tế toàn bộ ảnh (JPEG/PNG/WEBP)
    validateDecodableImage(file, extension);

    return extension;
  }

  private boolean isReaderFormatMatchingExtension(String formatName, String extension) {
    if (formatName == null) {
      return false;
    }
    String normalized = formatName.trim().toLowerCase();
    if ("jpg".equals(extension) || "jpeg".equals(extension)) {
      return "jpeg".equals(normalized) || "jpg".equals(normalized);
    }
    if ("png".equals(extension)) {
      return "png".equals(normalized);
    }
    if ("webp".equals(extension)) {
      return "webp".equals(normalized);
    }
    return false;
  }

  private void validateDecodableImage(MultipartFile file, String extension) {
    try (InputStream inputStream = file.getInputStream();
        ImageInputStream imageInputStream =
            inputStream != null ? ImageIO.createImageInputStream(inputStream) : null) {
      if (imageInputStream == null) {
        throw new IllegalArgumentException(
            "File hình ảnh bị hỏng hoặc không thể giải mã (chỉ chấp nhận JPG, PNG hoặc WEBP hợp lệ)");
      }

      Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInputStream);
      if (!readers.hasNext()) {
        throw new IllegalArgumentException(
            "File hình ảnh bị hỏng hoặc không thể giải mã (chỉ chấp nhận JPG, PNG hoặc WEBP hợp lệ)");
      }

      ImageReader reader = readers.next();
      try {
        if (!isReaderFormatMatchingExtension(reader.getFormatName(), extension)) {
          throw new IllegalArgumentException(
              "Định dạng nội dung hình ảnh không khớp với phần mở rộng hoặc MIME type");
        }

        reader.setInput(imageInputStream, true, true);
        int width = reader.getWidth(0);
        int height = reader.getHeight(0);
        if (width <= 0 || height <= 0) {
          throw new IllegalArgumentException("Kích thước hình ảnh không hợp lệ");
        }
        long totalPixels = (long) width * (long) height;
        if (width > MAX_IMAGE_WIDTH
            || height > MAX_IMAGE_HEIGHT
            || totalPixels > MAX_IMAGE_PIXELS) {
          throw new IllegalArgumentException(
              "Kích thước hình ảnh vượt quá giới hạn cho phép (tối đa "
                  + MAX_IMAGE_WIDTH
                  + "x"
                  + MAX_IMAGE_HEIGHT
                  + " pixel)");
        }

        BufferedImage decoded = reader.read(0);
        if (decoded == null || decoded.getWidth() != width || decoded.getHeight() != height) {
          throw new IllegalArgumentException(
              "File hình ảnh bị hỏng hoặc không thể giải mã (chỉ chấp nhận JPG, PNG hoặc WEBP hợp lệ)");
        }
      } finally {
        reader.dispose();
      }
    } catch (IllegalArgumentException ex) {
      throw ex;
    } catch (IOException | RuntimeException ex) {
      throw new IllegalArgumentException(
          "File hình ảnh bị hỏng hoặc không thể giải mã (chỉ chấp nhận JPG, PNG hoặc WEBP hợp lệ)");
    }
  }

  private void deletePathsQuietly(List<Path> paths) {
    if (paths == null) {
      return;
    }
    for (Path path : paths) {
      if (path == null) {
        continue;
      }
      try {
        Files.deleteIfExists(path);
      } catch (IOException ignored) {
      }
    }
  }

  private void deleteDirectoryQuietly(Path dir) {
    if (dir == null || !Files.exists(dir) || !Files.isDirectory(dir)) {
      return;
    }
    try (Stream<Path> walk = Files.walk(dir)) {
      walk.sorted(Comparator.reverseOrder())
          .forEach(
              path -> {
                try {
                  Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
              });
    } catch (IOException ignored) {
    }
  }

  private void registerCleanupOnRollback(List<Path> createdFiles) {
    if (createdFiles == null || createdFiles.isEmpty()) {
      return;
    }
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      List<Path> snapshot = new ArrayList<>(createdFiles);
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
              if (status != TransactionSynchronization.STATUS_COMMITTED) {
                deletePathsQuietly(snapshot);
              }
            }
          });
    }
  }

  private void deletePathsAfterCommit(List<Path> filesToDelete) {
    if (filesToDelete == null || filesToDelete.isEmpty()) {
      return;
    }
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      List<Path> snapshot = new ArrayList<>(filesToDelete);
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              deletePathsQuietly(snapshot);
            }
          });
    } else {
      deletePathsQuietly(filesToDelete);
    }
  }

  private void deleteDirectoryAfterCommit(Path dir) {
    if (dir == null) {
      return;
    }
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              deleteDirectoryQuietly(dir);
            }
          });
    } else {
      deleteDirectoryQuietly(dir);
    }
  }

  private Path resolveProductDirectory(String productId) {
    if (productId == null
        || productId.isBlank()
        || productId.contains("..")
        || productId.contains("/")
        || productId.contains("\\")) {
      throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
    }
    Path uploadRoot = getUploadRootPath();
    Path productDir = uploadRoot.resolve("products").resolve(productId).normalize();
    if (!productDir.startsWith(uploadRoot)) {
      throw new IllegalArgumentException("Đường dẫn thư mục sản phẩm không hợp lệ");
    }
    return productDir;
  }

  private List<ProductImage> saveProductImages(
      Product product, List<MultipartFile> files, List<String> extensions) {
    Path productDir = resolveProductDirectory(product.getId());
    try {
      Files.createDirectories(productDir);
    } catch (IOException e) {
      throw new RuntimeException("Không thể tạo thư mục lưu hình ảnh", e);
    }

    List<ProductImage> savedImages = new ArrayList<>();
    List<Path> createdFiles = new ArrayList<>();
    try {
      for (int i = 0; i < files.size(); i++) {
        MultipartFile file = files.get(i);
        String extension = extensions.get(i);
        String filename = product.getId() + "_" + UUID.randomUUID() + "." + extension;
        Path destinationFile = productDir.resolve(filename).normalize();
        if (!destinationFile.startsWith(productDir)) {
          throw new IllegalArgumentException("Đường dẫn lưu hình ảnh không hợp lệ");
        }
        try {
          // Đăng ký đường dẫn trước khi ghi để dọn sạch kể cả khi file bị ghi dở rồi ném lỗi IO
          createdFiles.add(destinationFile);
          file.transferTo(destinationFile.toFile());
        } catch (IOException e) {
          throw new RuntimeException("Lưu hình " + file.getOriginalFilename() + " thất bại", e);
        }

        String relativePath = "/uploads/products/" + product.getId() + "/" + filename;
        ProductImage productImage =
            ProductImage.builder().image(relativePath).product(product).build();
        savedImages.add(productImageRepository.save(productImage));
      }
      productImageRepository.flush();
    } catch (RuntimeException ex) {
      deletePathsQuietly(createdFiles);
      throw ex;
    }

    registerCleanupOnRollback(createdFiles);
    return savedImages;
  }

  // Lấy tất cả sản phẩm cho quản trị (giữ tương thích 4 tham số)
  public Page<ProductDTO> getAllProducts(int page, int limit, String q, Integer status) {
    if (status != null && status != 0 && status != 1) {
      throw new IllegalArgumentException("Trạng thái sản phẩm không hợp lệ");
    }
    int safePage = Math.max(1, page);
    int safeLimit = Math.max(1, Math.min(limit, MAX_ADMIN_LIMIT));
    Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());

    Page<Product> productPage;
    if (q != null && !q.isBlank()) {
      productPage = productRepository.searchAdmin(q.trim(), status, pageable);
    } else if (status != null) {
      productPage = productRepository.findByStatus(status, pageable);
    } else {
      productPage = productRepository.findAll(pageable);
    }

    return productPage.map(this::convertToDTO);
  }

  // Lấy tất cả sản phẩm cho quản trị kèm lọc theo danh mục và thương hiệu (giữ tương thích 6 tham
  // số)
  public Page<ProductDTO> getAllProducts(
      int page, int limit, String q, Integer status, String categoryId, String brandId) {
    return getAllProducts(page, limit, q, status, categoryId, brandId, null);
  }

  // Lấy tất cả sản phẩm cho quản trị kèm lọc danh mục, thương hiệu và tình trạng tồn kho
  public Page<ProductDTO> getAllProducts(
      int page,
      int limit,
      String q,
      Integer status,
      String categoryId,
      String brandId,
      String stockStatus) {
    String cleanCategoryId =
        (categoryId != null && !categoryId.isBlank()) ? categoryId.trim() : null;
    String cleanBrandId = (brandId != null && !brandId.isBlank()) ? brandId.trim() : null;
    String cleanStockStatus =
        (stockStatus != null && !stockStatus.isBlank()) ? stockStatus.trim().toLowerCase() : null;

    if (cleanStockStatus != null
        && !"in_stock".equals(cleanStockStatus)
        && !"out_of_stock".equals(cleanStockStatus)) {
      throw new IllegalArgumentException("Bộ lọc tình trạng tồn kho không hợp lệ");
    }

    if (cleanCategoryId == null && cleanBrandId == null && cleanStockStatus == null) {
      return getAllProducts(page, limit, q, status);
    }

    if (status != null && status != 0 && status != 1) {
      throw new IllegalArgumentException("Trạng thái sản phẩm không hợp lệ");
    }
    int safePage = Math.max(1, page);
    int safeLimit = Math.max(1, Math.min(limit, MAX_ADMIN_LIMIT));
    Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());
    String keyword = (q != null && !q.isBlank()) ? q.trim() : null;

    Page<Product> productPage =
        productRepository.findAdminProducts(
            keyword, status, cleanCategoryId, cleanBrandId, cleanStockStatus, pageable);
    return productPage.map(this::convertToDTO);
  }

  private Page<ProductDTO> queryCatalog(
      String categorySlug,
      boolean discountedOnly,
      int page,
      String q,
      String sort,
      Long min,
      Long max) {
    int limit = 12;
    int status = 1;
    String keyword = (q != null && !q.isBlank()) ? q.trim() : null;
    String sortMode = sort != null ? sort.trim() : "";

    Pageable defaultPageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    Pageable unsortedPageable = PageRequest.of(page - 1, limit);

    Page<Product> productPage;
    switch (sortMode) {
      case "price-asc":
        productPage =
            productRepository.findCatalogOrderByEffectivePriceAsc(
                categorySlug, discountedOnly, keyword, status, min, max, unsortedPageable);
        break;
      case "price-desc":
        productPage =
            productRepository.findCatalogOrderByEffectivePriceDesc(
                categorySlug, discountedOnly, keyword, status, min, max, unsortedPageable);
        break;
      case "bestseller":
        productPage =
            productRepository.findCatalogOrderByTotalSold(
                categorySlug, discountedOnly, keyword, status, min, max, unsortedPageable);
        break;
      default:
        productPage =
            productRepository.findCatalog(
                categorySlug, discountedOnly, keyword, status, min, max, defaultPageable);
    }

    return productPage.map(this::convertToDTO);
  }

  // Lấy sản phẩm đang bán (status = 1)
  public Page<ProductDTO> getAllActiveProducts(
      int page, String q, String sort, Long min, Long max) {
    return queryCatalog(null, false, page, q, sort, min, max);
  }

  // Lấy sản phẩm đang bán và giảm giá
  public Page<ProductDTO> getDiscountedActiveProducts(
      int page, String q, String sort, Long min, Long max) {
    return queryCatalog(null, true, page, q, sort, min, max);
  }

  // Lấy sản phẩm đang bán theo danh mục
  public Page<ProductDTO> getActiveProductsByCategory(
      String slug, int page, String q, String sort, Long min, Long max) {
    return queryCatalog(slug, false, page, q, sort, min, max);
  }

  // Top sản phẩm bán chạy cho quản trị
  public List<ProductDTO> getAllProductsByTotalSold() {
    List<Integer> statuses = Arrays.asList(0, 1);
    Pageable top = PageRequest.of(0, 12);
    List<Product> products =
        productRepository.findByStatusInOrderByTotalSold(statuses, top).getContent();
    return products.stream().map(this::convertToDTO).collect(Collectors.toList());
  }

  // Top sản phẩm bán chạy đang hiển thị cho khách
  public List<ProductDTO> getActiveProductsByTotalSold() {
    List<Integer> statuses = Collections.singletonList(1);
    Pageable top = PageRequest.of(0, 12);
    List<Product> products =
        productRepository.findByStatusInOrderByTotalSold(statuses, top).getContent();
    return products.stream().map(this::convertToDTO).collect(Collectors.toList());
  }

  // Lấy chi tiết sản phẩm đang bán theo slug
  public ProductDetailDTO getProductBySlug(String slug) {
    Product product =
        productRepository
            .findBySlugAndStatus(slug, 1)
            .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy sản phẩm"));
    return convertToDetailDTO(product, product.getImages());
  }

  // Lấy chi tiết sản phẩm theo id (quản trị)
  public ProductDetailDTO getProductById(String id) {
    Product product =
        productRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy sản phẩm"));
    return convertToDetailDTO(product, product.getImages());
  }

  // Tạo sản phẩm mới
  @Transactional
  public ProductDetailDTO createProduct(Product product, List<MultipartFile> files) {
    validateProductFields(product, true);

    if (files == null || files.isEmpty()) {
      throw new IllegalArgumentException("Sản phẩm phải có ít nhất một hình ảnh");
    }

    String normalizedName = normalizeSingleLine(product.getName());
    String slug = SlugUtil.toSlug(normalizedName);

    if (productRepository.findByName(normalizedName).isPresent()
        || productRepository.findBySlug(slug).isPresent()) {
      throw new IllegalArgumentException("Tên sản phẩm đã tồn tại");
    }

    if (product.getCategory() == null || product.getCategory().getId() == null) {
      throw new IllegalArgumentException("Danh mục sản phẩm không được để trống");
    }
    Category category =
        categoryRepository
            .findById(product.getCategory().getId())
            .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy danh mục"));

    if (product.getBrand() == null || product.getBrand().getId() == null) {
      throw new IllegalArgumentException("Thương hiệu sản phẩm không được để trống");
    }
    Brand brand =
        brandRepository
            .findById(product.getBrand().getId())
            .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy thương hiệu"));

    // Kiểm tra hợp lệ file trước khi lưu sản phẩm vào DB
    List<String> validatedExtensions = new ArrayList<>(files.size());
    for (MultipartFile file : files) {
      validatedExtensions.add(validateImageFileAndGetExtension(file));
    }

    product.setName(normalizedName);
    product.setSlug(slug);
    product.setSaleUnit(product.getSaleUnit().trim());
    product.setSpecification(normalizeSingleLine(product.getSpecification()));
    if (product.getDiscount() == null) {
      product.setDiscount(0L);
    }
    if (product.getStatus() == null) {
      product.setStatus(1);
    }
    product.setCategory(category);
    product.setBrand(brand);

    if (Integer.valueOf(0).equals(category.getStatus())) {
      product.setStatus(0);
    }

    Product savedProduct = productRepository.save(product);
    List<ProductImage> savedImages = saveProductImages(savedProduct, files, validatedExtensions);
    savedProduct.setImages(savedImages);

    return convertToDetailDTO(savedProduct, savedImages);
  }

  // Cập nhật sản phẩm
  @Transactional
  public ProductDetailDTO updateProduct(
      String id, Product updatedProductData, List<MultipartFile> files) {
    Product existingProduct =
        productRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    validateProductFields(updatedProductData, false);

    String normalizedName = normalizeSingleLine(updatedProductData.getName());
    String newSlug = SlugUtil.toSlug(normalizedName);

    productRepository
        .findByName(normalizedName)
        .filter(p -> !p.getId().equals(id))
        .ifPresent(
            p -> {
              throw new IllegalArgumentException("Tên sản phẩm đã tồn tại");
            });

    productRepository
        .findBySlug(newSlug)
        .filter(p -> !p.getId().equals(id))
        .ifPresent(
            p -> {
              throw new IllegalArgumentException("Tên sản phẩm đã tồn tại");
            });

    Category targetCategory = existingProduct.getCategory();
    if (updatedProductData.getCategory() != null
        && updatedProductData.getCategory().getId() != null) {
      targetCategory =
          categoryRepository
              .findById(updatedProductData.getCategory().getId())
              .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy danh mục"));
    }

    Brand targetBrand = existingProduct.getBrand();
    if (updatedProductData.getBrand() != null && updatedProductData.getBrand().getId() != null) {
      targetBrand =
          brandRepository
              .findById(updatedProductData.getBrand().getId())
              .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy thương hiệu"));
    }

    Integer targetStatus =
        updatedProductData.getStatus() != null
            ? updatedProductData.getStatus()
            : existingProduct.getStatus();

    if (Integer.valueOf(1).equals(targetStatus)) {
      if (targetCategory != null && Integer.valueOf(0).equals(targetCategory.getStatus())) {
        throw new IllegalStateException(
            "Không thể hiện sản phẩm vì danh mục của sản phẩm đang bị ẩn");
      }
      boolean hasNewFiles = files != null && !files.isEmpty();
      if (!Integer.valueOf(1).equals(existingProduct.getStatus())
          && !hasNewFiles
          && productImageRepository.countByProduct(existingProduct) == 0) {
        throw new IllegalStateException("Không thể hiện sản phẩm chưa có hình ảnh");
      }
    }

    String normalizedSaleUnit = updatedProductData.getSaleUnit().trim();
    String normalizedSpecification = normalizeSingleLine(updatedProductData.getSpecification());

    boolean saleUnitChanged = !normalizedSaleUnit.equals(existingProduct.getSaleUnit());
    boolean packagingSpecChanged =
        !extractPackagingNumbers(existingProduct.getSpecification())
            .equals(extractPackagingNumbers(normalizedSpecification));

    if (saleUnitChanged) {
      if (orderDetailRepository.existsByProduct(existingProduct)
          || cartItemRepository.existsByProduct(existingProduct)) {
        throw new IllegalStateException(
            "Không thể thay đổi đơn vị bán khi sản phẩm đã có trong đơn hàng hoặc giỏ hàng");
      }
      if (existingProduct.getStock() != null && existingProduct.getStock() > 0) {
        throw new IllegalStateException(
            "Vui lòng đưa tồn kho hiện tại về 0 trước khi thay đổi đơn vị bán");
      }
    }

    if (packagingSpecChanged
        && (orderDetailRepository.existsByProduct(existingProduct)
            || cartItemRepository.existsByProduct(existingProduct))) {
      throw new IllegalStateException(
          "Không thể thay đổi thông số quy cách đóng gói sang mặt hàng khác khi sản phẩm đã có"
              + " trong đơn hàng hoặc giỏ hàng; vui lòng tạo mã sản phẩm mới");
    }

    List<String> validatedExtensions = new ArrayList<>();
    if (files != null && !files.isEmpty()) {
      for (MultipartFile file : files) {
        validatedExtensions.add(validateImageFileAndGetExtension(file));
      }
    }

    existingProduct.setName(normalizedName);
    existingProduct.setSlug(newSlug);
    existingProduct.setSaleUnit(normalizedSaleUnit);
    existingProduct.setSpecification(normalizedSpecification);
    existingProduct.setDescription(updatedProductData.getDescription());
    existingProduct.setPrice(updatedProductData.getPrice());
    existingProduct.setDiscount(
        updatedProductData.getDiscount() != null ? updatedProductData.getDiscount() : 0L);
    // Bảo toàn tồn kho hiện tại trong DB: không ghi đè stock qua PUT /api/product/{id} để tránh
    // làm mất số tồn kho vừa được nhân viên kho (PATCH /api/product/stock/{id}) hoặc đơn hàng cập
    // nhật
    existingProduct.setStatus(targetStatus);
    existingProduct.setCategory(targetCategory);
    existingProduct.setBrand(targetBrand);

    Product updatedProduct = productRepository.save(existingProduct);

    List<ProductImage> currentImages = new ArrayList<>();
    List<ProductImage> existingImages = productImageRepository.findByProduct(updatedProduct);
    if (existingImages != null) {
      currentImages.addAll(existingImages);
    }

    if (files != null && !files.isEmpty()) {
      currentImages.addAll(saveProductImages(updatedProduct, files, validatedExtensions));
    }

    return convertToDetailDTO(updatedProduct, currentImages);
  }

  // Cập nhật tồn kho sản phẩm (dành riêng cho ADMIN và WAREHOUSE_STAFF)
  @Transactional
  public Product updateProductStock(String id, Integer stock) {
    if (stock == null || stock < 0) {
      throw new IllegalArgumentException("Số lượng tồn kho phải lớn hơn hoặc bằng 0");
    }
    if (stock > MAX_STOCK) {
      throw new IllegalArgumentException("Số lượng tồn kho không được vượt quá 1.000.000");
    }

    Product product =
        productRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    product.setStock(stock);
    return productRepository.save(product);
  }

  // Cập nhật trạng thái sản phẩm
  @Transactional
  public Product updateProductStatus(String id, Integer status) {
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái sản phẩm không hợp lệ");
    }

    Product product =
        productRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    if (status == 1) {
      if (product.getCategory() != null
          && Integer.valueOf(0).equals(product.getCategory().getStatus())) {
        throw new IllegalStateException(
            "Không thể hiện sản phẩm vì danh mục của sản phẩm đang bị ẩn");
      }
      if (productImageRepository.countByProduct(product) == 0) {
        throw new IllegalStateException("Không thể hiện sản phẩm chưa có hình ảnh");
      }
    }

    product.setStatus(status);
    return productRepository.save(product);
  }

  // Xóa sản phẩm
  @Transactional
  public void deleteProduct(String id) {
    Product product =
        productRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    if (orderDetailRepository.existsByProduct(product)) {
      throw new IllegalStateException("Sản phẩm này không thể bị xóa vì đã được mua hàng");
    }

    if (cartItemRepository.existsByProduct(product)) {
      throw new IllegalStateException(
          "Sản phẩm này không thể bị xóa vì đang có trong giỏ hàng của người dùng");
    }

    List<ProductImage> images = productImageRepository.findByProduct(product);
    productImageRepository.deleteAll(images);
    productRepository.deleteById(id);

    Path productDir = resolveProductDirectory(product.getId());
    deleteDirectoryAfterCommit(productDir);
  }

  // Cập nhật (thay thế) hình ảnh sản phẩm — bắt buộc productId và kiểm tra đồng bộ danh sách
  @Transactional
  public void updateProductImages(
      List<MultipartFile> files, List<String> oldImageIds, String productId) {
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("Mã sản phẩm không được để trống");
    }
    String cleanProductId = productId.trim();

    if (oldImageIds == null || oldImageIds.isEmpty() || files == null || files.isEmpty()) {
      throw new IllegalArgumentException(
          "Danh sách ảnh cần thay thế và file mới không được để trống");
    }

    if (files.size() != oldImageIds.size()) {
      throw new IllegalArgumentException("Số lượng file mới phải bằng số lượng ảnh cần thay thế");
    }

    Set<String> uniqueImageIds = new HashSet<>();
    for (String rawId : oldImageIds) {
      if (rawId == null || rawId.isBlank()) {
        throw new IllegalArgumentException("Mã hình ảnh cần thay thế không hợp lệ");
      }
      if (!uniqueImageIds.add(rawId.trim())) {
        throw new IllegalArgumentException(
            "Danh sách mã hình ảnh cần thay thế không được trùng lặp");
      }
    }

    // Validate toàn bộ file mới (magic bytes + giải mã thực tế + giới hạn kích thước) trước khi
    // chạm DB/ổ đĩa
    int size = files.size();
    List<String> extensions = new ArrayList<>(size);
    for (int i = 0; i < size; i++) {
      extensions.add(validateImageFileAndGetExtension(files.get(i)));
    }

    // Khóa bản ghi sản phẩm để tuần tự hóa các thao tác thay/xóa ảnh đồng thời
    productRepository
        .findByIdForUpdate(cleanProductId)
        .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    List<ProductImage> targetImages = new ArrayList<>(size);
    List<Path> oldPaths = new ArrayList<>(size);
    for (int i = 0; i < size; i++) {
      String imageId = oldImageIds.get(i).trim();
      ProductImage productImage =
          productImageRepository
              .findById(imageId)
              .orElseThrow(() -> new EntityNotFoundException("Hình không tìm thấy"));

      String actualProductId =
          productImage.getProduct() != null ? productImage.getProduct().getId() : null;
      if (!cleanProductId.equals(actualProductId)) {
        throw new IllegalArgumentException("Hình ảnh không thuộc sản phẩm đang chỉnh sửa");
      }

      Path oldPath = resolveStoredImagePath(productImage.getImage());
      if (!Files.exists(oldPath)) {
        throw new IllegalStateException("File hình ảnh gốc không tồn tại trên hệ thống");
      }
      targetImages.add(productImage);
      oldPaths.add(oldPath);
    }

    Path targetDir = resolveProductDirectory(cleanProductId);
    List<Path> createdFiles = new ArrayList<>();
    List<Path> oldPathsToDelete = new ArrayList<>();
    try {
      Files.createDirectories(targetDir);
      for (int i = 0; i < size; i++) {
        ProductImage productImage = targetImages.get(i);
        Path oldPath = oldPaths.get(i);
        MultipartFile file = files.get(i);
        String newExtension = extensions.get(i);

        // Luôn tạo file mới tên UUID an toàn để không làm hỏng file cũ nếu giao dịch lỗi/rollback
        String newFilename = cleanProductId + "_" + UUID.randomUUID() + "." + newExtension;
        Path newPath = targetDir.resolve(newFilename).normalize();
        if (!newPath.startsWith(targetDir)) {
          throw new IllegalArgumentException("Đường dẫn lưu hình ảnh không hợp lệ");
        }

        // Đăng ký trước khi transferTo để dọn sạch kể cả file ghi dở nếu lỗi IO giữa chừng
        createdFiles.add(newPath);
        file.transferTo(newPath.toFile());

        productImage.setImage("/uploads/products/" + cleanProductId + "/" + newFilename);
        productImageRepository.save(productImage);
        oldPathsToDelete.add(oldPath);
      }
      productImageRepository.flush();
    } catch (IOException e) {
      deletePathsQuietly(createdFiles);
      throw new RuntimeException("Lưu hình ảnh thất bại", e);
    } catch (RuntimeException e) {
      deletePathsQuietly(createdFiles);
      throw e;
    }

    registerCleanupOnRollback(createdFiles);
    deletePathsAfterCommit(oldPathsToDelete);
  }

  // Xóa hình ảnh sản phẩm — bắt buộc productId và khóa sản phẩm chống race condition ảnh cuối cùng
  @Transactional
  public void deleteProductImage(String imageId, String productId) {
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("Mã sản phẩm không được để trống");
    }
    String cleanProductId = productId.trim();

    Product product =
        productRepository
            .findByIdForUpdate(cleanProductId)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    ProductImage image =
        productImageRepository
            .findById(imageId)
            .orElseThrow(() -> new EntityNotFoundException("Hình không tìm thấy"));

    String actualProductId = image.getProduct() != null ? image.getProduct().getId() : null;
    if (!cleanProductId.equals(actualProductId)) {
      throw new IllegalArgumentException("Hình ảnh không thuộc sản phẩm đang chỉnh sửa");
    }

    if (Integer.valueOf(1).equals(product.getStatus())
        && productImageRepository.countByProduct(product) <= 1) {
      throw new IllegalStateException("Không thể xóa ảnh cuối cùng của sản phẩm đang kinh doanh");
    }

    Path imagePath = resolveStoredImagePath(image.getImage());
    productImageRepository.delete(image);
    productImageRepository.flush();
    deletePathsAfterCommit(List.of(imagePath));
  }
}
