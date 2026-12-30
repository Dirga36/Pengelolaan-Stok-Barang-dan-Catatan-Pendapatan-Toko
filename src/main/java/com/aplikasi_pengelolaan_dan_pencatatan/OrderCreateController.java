package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItemRequest;
import com.aplikasi_pengelolaan_dan_pencatatan.model.Product;
import com.aplikasi_pengelolaan_dan_pencatatan.service.OrderService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.ProductService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrderCreateController {

    @FXML
    private TextField searchField;

    @FXML
    private VBox productList;

    @FXML
    private VBox cartList;

    @FXML
    private Label productCountLabel;

    @FXML
    private Label cartCountLabel;

    @FXML
    private Label totalLabel;

    @FXML
    private Label serviceMessageLabel;

    @FXML
    private Button saveButton;

    private final ProductService productService = new ProductService();
    private final OrderService orderService = new OrderService();
    private List<Product> products = List.of();
    private final Map<Long, Integer> cart = new LinkedHashMap<>();
    private Runnable onOrderSaved = () -> { };
    private boolean stockWarning;

    @FXML
    private void initialize() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> renderProducts());
        refreshProducts();
    }

    public void setOnOrderSaved(Runnable onOrderSaved) {
        this.onOrderSaved = onOrderSaved == null ? () -> { } : onOrderSaved;
    }

    @FXML
    private void saveOrder() {
        if (!validateCart()) {
            return;
        }

        try {
            List<OrderItemRequest> requestedItems = cart.entrySet().stream()
                    .map(entry -> new OrderItemRequest(entry.getKey(), entry.getValue()))
                    .toList();
            var order = orderService.createOrder(requestedItems);
            cart.clear();
            stockWarning = false;
            refreshProducts();
            renderCart();
            showMessage("Pesanan " + order.orderNumber()
                    + " berhasil disimpan sebagai Menunggu Pembayaran.", false);
            try {
                onOrderSaved.run();
            } catch (IllegalStateException exception) {
                showMessage("Pesanan tersimpan, tetapi badge pembayaran gagal diperbarui: "
                        + exception.getMessage(), true);
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            refreshProducts();
            renderCart();
            showMessage(exception.getMessage(), true);
        }
    }

    private void refreshProducts() {
        try {
            products = productService.listProducts();
            renderProducts();
            validateCart();
            renderCart();
        } catch (IllegalStateException exception) {
            products = List.of();
            renderProducts();
            showMessage(exception.getMessage(), true);
        }
    }

    private void renderProducts() {
        if (productList == null) {
            return;
        }
        productList.getChildren().clear();
        String query = searchField == null || searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Product> matchingProducts = products.stream()
                .filter(product -> product.name().toLowerCase(Locale.ROOT).contains(query)
                        || product.code().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        productCountLabel.setText(matchingProducts.size() + " barang");

        if (matchingProducts.isEmpty()) {
            productList.getChildren().add(new Label(
                    products.isEmpty() ? "Belum ada barang terdaftar." : "Barang tidak ditemukan."));
            return;
        }

        for (Product product : matchingProducts) {
            productList.getChildren().add(createProductRow(product));
        }
    }

    private HBox createProductRow(Product product) {
        Label name = new Label(product.name());
        name.getStyleClass().add("order-product-name");
        Label detail = new Label(product.code() + " · " + IndonesianFormat.formatRupiah(product.sellingPrice()));
        detail.getStyleClass().add("order-product-detail");
        Label stock = new Label("Sisa " + product.stock() + " pcs");
        stock.getStyleClass().add(product.stock() > 0 ? "order-stock-available" : "order-stock-empty");

        VBox productInfo = new VBox(4, name, detail, stock);
        productInfo.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(productInfo, javafx.scene.layout.Priority.ALWAYS);

        TextField quantityField = new TextField("1");
        quantityField.setPromptText("Qty");
        quantityField.setPrefWidth(58);
        quantityField.getStyleClass().add("order-quantity-field");
        Button addButton = new Button("Tambah");
        addButton.getStyleClass().add("order-add-button");
        addButton.setDisable(product.stock() <= 0);
        addButton.setOnAction(event -> addToCart(product, quantityField.getText()));

        HBox row = new HBox(10, productInfo, quantityField, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("order-product-row");
        return row;
    }

    private void addToCart(Product product, String quantityText) {
        Integer quantity = parsePositiveInteger(quantityText);
        if (quantity == null) {
            showMessage("Masukkan jumlah barang berupa angka bulat lebih dari 0.", true);
            return;
        }

        int currentQuantity = cart.getOrDefault(product.id(), 0);
        long requestedTotal = (long) currentQuantity + quantity;
        if (requestedTotal > product.stock()) {
            stockWarning = true;
            int remaining = Math.max(0, product.stock() - currentQuantity);
            showMessage("Stok " + product.name() + " tidak mencukupi. Sisa stok yang dapat ditambahkan: "
                    + remaining + " pcs.", true);
            updateSaveButton();
            return;
        }

        cart.put(product.id(), (int) requestedTotal);
        stockWarning = false;
        clearServiceMessage();
        validateCart();
        renderCart();
        renderProducts();
    }

    private void renderCart() {
        if (cartList == null) {
            return;
        }
        cartList.getChildren().clear();
        long totalQuantity = cart.values().stream().mapToLong(Integer::longValue).sum();
        cartCountLabel.setText(totalQuantity + " item");

        if (cart.isEmpty()) {
            Label empty = new Label("Daftar belanja masih kosong.");
            empty.getStyleClass().add("order-empty-cart");
            cartList.getChildren().add(empty);
        } else {
            for (Map.Entry<Long, Integer> entry : new ArrayList<>(cart.entrySet())) {
                Product product = findProduct(entry.getKey());
                if (product != null) {
                    cartList.getChildren().add(createCartRow(product, entry.getValue()));
                }
            }
        }

        updateTotal();
        updateSaveButton();
    }

    private HBox createCartRow(Product product, int quantity) {
        Label name = new Label(product.name());
        name.getStyleClass().add("order-product-name");
        Label detail = new Label(IndonesianFormat.formatRupiah(product.sellingPrice()) + " / pcs");
        detail.getStyleClass().add("order-product-detail");
        VBox info = new VBox(4, name, detail);
        HBox.setHgrow(info, javafx.scene.layout.Priority.ALWAYS);

        Button decreaseButton = new Button("−");
        decreaseButton.getStyleClass().add("order-quantity-button");
        decreaseButton.setOnAction(event -> setCartQuantity(product, quantity - 1));
        TextField quantityField = new TextField(Integer.toString(quantity));
        quantityField.setPrefWidth(48);
        quantityField.getStyleClass().add("order-quantity-field");
        quantityField.setOnAction(event -> commitCartQuantity(product, quantityField.getText()));
        quantityField.focusedProperty().addListener((observable, wasFocused, isFocused) -> {
            if (wasFocused && !isFocused) {
                commitCartQuantity(product, quantityField.getText());
            }
        });
        Button increaseButton = new Button("+");
        increaseButton.getStyleClass().add("order-quantity-button");
        increaseButton.setOnAction(event -> {
            if (quantity == Integer.MAX_VALUE) {
                stockWarning = true;
                showMessage("Jumlah " + product.name() + " sudah mencapai batas jumlah yang didukung.", true);
                updateSaveButton();
            } else {
                setCartQuantity(product, quantity + 1);
            }
        });
        Label subtotal = new Label(formatSubtotal(product, quantity));
        subtotal.getStyleClass().add("order-line-total");
        Button removeButton = new Button("Hapus");
        removeButton.getStyleClass().add("order-remove-button");
        removeButton.setOnAction(event -> {
            cart.remove(product.id());
            stockWarning = false;
            clearServiceMessage();
            renderCart();
        });

        HBox quantityControls = new HBox(4, decreaseButton, quantityField, increaseButton);
        quantityControls.setAlignment(Pos.CENTER);
        VBox right = new VBox(7, quantityControls, subtotal, removeButton);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(12, info, right);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("order-cart-row");
        return row;
    }

    private void commitCartQuantity(Product product, String text) {
        Integer quantity = parsePositiveInteger(text);
        if (quantity == null) {
            showMessage("Jumlah " + product.name() + " harus berupa angka bulat lebih dari 0.", true);
            return;
        }
        setCartQuantity(product, quantity);
    }

    private void setCartQuantity(Product product, int quantity) {
        if (quantity <= 0) {
            cart.remove(product.id());
            stockWarning = false;
            clearServiceMessage();
            validateCart();
            renderCart();
            return;
        }
        cart.put(product.id(), quantity);
        if (quantity > product.stock()) {
            stockWarning = true;
            showMessage("Jumlah " + product.name() + " melebihi sisa stok "
                    + product.stock() + " pcs. Kurangi jumlah sebelum menyimpan.", true);
        } else {
            stockWarning = false;
            clearServiceMessage();
        }
        validateCart();
        renderCart();
    }

    private boolean validateCart() {
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = findProduct(entry.getKey());
            if (product == null || entry.getValue() > product.stock()) {
                stockWarning = true;
                if (product != null) {
                    showMessage("Jumlah " + product.name() + " melebihi sisa stok "
                            + product.stock() + " pcs. Kurangi jumlah sebelum menyimpan.", true);
                } else {
                    showMessage("Barang pada keranjang tidak lagi tersedia. Hapus barang tersebut sebelum menyimpan.",
                            true);
                }
                updateSaveButton();
                return false;
            }
        }
        stockWarning = false;
        updateSaveButton();
        return !cart.isEmpty();
    }

    private void updateTotal() {
        long total = 0;
        try {
            for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
                Product product = findProduct(entry.getKey());
                if (product != null) {
                    total = Math.addExact(total, Math.multiplyExact(product.sellingPrice(), entry.getValue()));
                }
            }
            totalLabel.setText(IndonesianFormat.formatRupiah(total));
        } catch (ArithmeticException exception) {
            totalLabel.setText("Total terlalu besar");
            stockWarning = true;
            showMessage("Total pesanan melebihi batas yang didukung.", true);
        }
    }

    private void updateSaveButton() {
        saveButton.setDisable(cart.isEmpty() || stockWarning);
    }

    private Product findProduct(long productId) {
        return products.stream().filter(product -> product.id() == productId).findFirst().orElse(null);
    }

    private static String formatSubtotal(Product product, int quantity) {
        try {
            return IndonesianFormat.formatRupiah(Math.multiplyExact(product.sellingPrice(), quantity));
        } catch (ArithmeticException exception) {
            return "Subtotal terlalu besar";
        }
    }

    private static Integer parsePositiveInteger(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            int value = Integer.parseInt(text.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void showMessage(String message, boolean isError) {
        serviceMessageLabel.setText(message == null ? "Terjadi kesalahan saat memproses pesanan." : message);
        serviceMessageLabel.getStyleClass().removeAll("order-success-message", "order-error-message");
        serviceMessageLabel.getStyleClass().add(isError ? "order-error-message" : "order-success-message");
        serviceMessageLabel.setVisible(true);
        serviceMessageLabel.setManaged(true);
    }

    private void clearServiceMessage() {
        serviceMessageLabel.setText("");
        serviceMessageLabel.setVisible(false);
        serviceMessageLabel.setManaged(false);
    }
}
