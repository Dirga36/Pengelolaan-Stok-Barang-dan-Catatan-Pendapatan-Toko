package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.Product;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;
import com.aplikasi_pengelolaan_dan_pencatatan.service.ProductService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.StockMovementService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import com.aplikasi_pengelolaan_dan_pencatatan.util.TimestampParser;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StockInController {

    private static final int HISTORY_LIMIT = 3;
    private static final DateTimeFormatter MOVEMENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy · HH.mm", Locale.forLanguageTag("id-ID"))
                    .withZone(ZoneId.systemDefault());

    @FXML
    private Button existingModeButton;

    @FXML
    private Button newModeButton;

    @FXML
    private VBox existingModeForm;

    @FXML
    private VBox newModeForm;

    @FXML
    private ComboBox<Product> productSelector;

    @FXML
    private Label productSelectionError;

    @FXML
    private TextField quantityField;

    @FXML
    private Node quantityInputWrap;

    @FXML
    private Label quantityError;

    @FXML
    private Label currentStockLabel;

    @FXML
    private Label stockAfterLabel;

    @FXML
    private TextField newProductNameField;

    @FXML
    private Label newProductNameError;

    @FXML
    private TextField newProductCodeField;

    @FXML
    private Label newProductCodeError;

    @FXML
    private TextField sellingPriceField;

    @FXML
    private Label sellingPriceError;

    @FXML
    private TextField openingStockField;

    @FXML
    private Node openingStockInputWrap;

    @FXML
    private Label openingStockError;

    @FXML
    private Label newProductPreview;

    @FXML
    private Label serviceMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private TableView<StockMovement> historyTable;

    @FXML
    private TableColumn<StockMovement, String> dateColumn;

    @FXML
    private TableColumn<StockMovement, String> productColumn;

    @FXML
    private TableColumn<StockMovement, String> quantityColumn;

    @FXML
    private TableColumn<StockMovement, String> typeColumn;

    private final ProductService productService = new ProductService();
    private final StockMovementService stockMovementService = new StockMovementService();
    private List<Product> products = new ArrayList<>();
    private Product selectedProduct;
    private boolean newProductMode;
    private boolean updatingProductSelector;

    @FXML
    private void initialize() {
        configureProductSelector();
        configureHistoryTable();
        quantityField.textProperty().addListener((observable, oldValue, newValue) -> updateRestockForm());
        newProductNameField.textProperty().addListener(
                (observable, oldValue, newValue) -> updateNewProductForm());
        newProductCodeField.textProperty().addListener(
                (observable, oldValue, newValue) -> updateNewProductForm());
        sellingPriceField.textProperty().addListener(
                (observable, oldValue, newValue) -> updateNewProductForm());
        openingStockField.textProperty().addListener(
                (observable, oldValue, newValue) -> updateNewProductForm());

        showExistingMode();
        refreshProducts();
        refreshHistory();
        updateRestockForm();
    }

    @FXML
    private void showExistingMode() {
        newProductMode = false;
        existingModeForm.setVisible(true);
        existingModeForm.setManaged(true);
        newModeForm.setVisible(false);
        newModeForm.setManaged(false);
        setActiveModeButton(existingModeButton);
        clearServiceMessage();
        updateRestockForm();
    }

    @FXML
    private void showNewMode() {
        newProductMode = true;
        existingModeForm.setVisible(false);
        existingModeForm.setManaged(false);
        newModeForm.setVisible(true);
        newModeForm.setManaged(true);
        setActiveModeButton(newModeButton);
        clearServiceMessage();
        updateNewProductForm();
    }

    @FXML
    private void saveStock() {
        clearServiceMessage();
        try {
            if (newProductMode) {
                if (!updateNewProductForm()) {
                    return;
                }
                productService.registerNewProduct(
                        newProductCodeField.getText(),
                        newProductNameField.getText(),
                        Long.parseLong(sellingPriceField.getText().trim()),
                        Integer.parseInt(openingStockField.getText().trim()));
            } else {
                if (!updateRestockForm()) {
                    return;
                }
                productService.restock(
                        selectedProduct.id(),
                        Integer.parseInt(quantityField.getText().trim()));
            }

            refreshProducts();
            refreshHistory();
            resetForm();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Barang Masuk");
            alert.setHeaderText("Penyimpanan berhasil");
            alert.setContentText("Data barang masuk berhasil disimpan.");
            alert.showAndWait();
        } catch (NumberFormatException exception) {
            showServiceMessage("Masukkan angka bulat yang valid pada kolom jumlah atau harga.", true);
        } catch (IllegalArgumentException exception) {
            showServiceMessage(exception.getMessage(), true);
        } catch (IllegalStateException exception) {
            showServiceMessage(exception.getMessage(), true);
        }
    }

    private void configureProductSelector() {
        productSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(Product product) {
                return product == null ? "" : formatProduct(product);
            }

            @Override
            public Product fromString(String value) {
                return findExactProduct(value);
            }
        });
        productSelector.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (updatingProductSelector || newValue == null) {
                return;
            }
            selectedProduct = newValue;
            updatingProductSelector = true;
            productSelector.setItems(FXCollections.observableArrayList(products));
            productSelector.getEditor().setText(formatProduct(newValue));
            updatingProductSelector = false;
            productSelectionError.setVisible(false);
            productSelectionError.setManaged(false);
            updateRestockForm();
        });
        productSelector.getEditor().textProperty().addListener((observable, oldValue, newValue) -> {
            if (updatingProductSelector) {
                return;
            }
            Product exactMatch = findExactProduct(newValue);
            if (exactMatch != null) {
                selectedProduct = exactMatch;
                updatingProductSelector = true;
                productSelector.setValue(exactMatch);
                productSelector.setItems(FXCollections.observableArrayList(products));
                updatingProductSelector = false;
            } else {
                selectedProduct = null;
                List<Product> matches = products.stream()
                        .filter(product -> matchesProduct(product, newValue))
                        .toList();
                updatingProductSelector = true;
                productSelector.setValue(null);
                productSelector.setItems(FXCollections.observableArrayList(matches));
                productSelector.getEditor().setText(newValue);
                updatingProductSelector = false;
                if (newValue != null && !newValue.isBlank() && !matches.isEmpty()
                        && productSelector.getEditor().isFocused()) {
                    productSelector.show();
                }
            }
            updateRestockForm();
        });
    }

    private void configureHistoryTable() {
        dateColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMovementDate(cell.getValue().createdAt())));
        productColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().productCode() + " · " + cell.getValue().productName()));
        quantityColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper("+" + cell.getValue().quantity() + " pcs"));
        typeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                isNewProductMovement(cell.getValue()) ? "Barang Baru" : "Restok"));
        typeColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("stock-type-new", "stock-type-restock");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add(item.equals("Barang Baru")
                            ? "stock-type-new"
                            : "stock-type-restock");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });
    }

    private void refreshProducts() {
        try {
            products = productService.listProducts();
            selectedProduct = null;
            updatingProductSelector = true;
            productSelector.setItems(FXCollections.observableArrayList(products));
            productSelector.setValue(null);
            productSelector.getEditor().clear();
            productSelector.setDisable(products.isEmpty());
            updatingProductSelector = false;
            productSelectionError.setVisible(false);
            productSelectionError.setManaged(false);
        } catch (IllegalStateException exception) {
            updatingProductSelector = false;
            showServiceMessage(exception.getMessage(), true);
        }
    }

    private void refreshHistory() {
        try {
            historyTable.setItems(FXCollections.observableArrayList(
                    stockMovementService.getRecentStockIns(HISTORY_LIMIT)));
        } catch (IllegalStateException exception) {
            showServiceMessage(exception.getMessage(), true);
        }
    }

    private boolean updateRestockForm() {
        Integer quantity = parsePositiveInteger(quantityField.getText());
        String quantityMessage = quantity == null
                ? quantityError(quantityField.getText())
                : "";
        if (quantity != null && selectedProduct != null
                && (long) selectedProduct.stock() + quantity > Integer.MAX_VALUE) {
            quantityMessage = "Jumlah stok melebihi batas yang didukung.";
            quantity = null;
        }
        setFieldError(quantityError, quantityMessage);
        setInvalidStyle(quantityInputWrap, quantity == null);
        String query = productSelector.getEditor().getText();
        boolean productNotFound = selectedProduct == null
                && query != null && !query.isBlank() && !products.isEmpty();
        setFieldError(productSelectionError, productNotFound
                ? "Barang tidak ditemukan. Pilih barang yang terdaftar."
                : "");
        setInvalidStyle(productSelector, productNotFound);

        if (selectedProduct == null) {
            currentStockLabel.setText("Stok saat ini: — pcs");
            stockAfterLabel.setText("Pilih barang untuk melihat pratinjau stok.");
        } else {
            currentStockLabel.setText(
                    "Stok saat ini: " + selectedProduct.stock() + " pcs");
            stockAfterLabel.setText(quantity == null
                    ? "Masukkan jumlah masuk untuk melihat pratinjau stok."
                    : "Contoh stok setelah simpan: "
                            + ((long) selectedProduct.stock() + quantity)
                            + " pcs jika ditambah " + quantity + " pcs");
        }

        boolean valid = selectedProduct != null && quantity != null;
        if (!newProductMode) {
            saveButton.setDisable(!valid);
        }
        return valid;
    }

    private boolean updateNewProductForm() {
        String nameError = newProductNameField.getText().isBlank()
                ? "Nama barang wajib diisi."
                : "";
        String codeError = newProductCodeField.getText().isBlank()
                ? "Kode barang wajib diisi."
                : "";
        Long price = parsePositiveLong(sellingPriceField.getText());
        String priceError = price == null ? priceError(sellingPriceField.getText()) : "";
        Integer openingStock = parsePositiveInteger(openingStockField.getText());
        String stockError = openingStock == null
                ? openingStockError(openingStockField.getText())
                : "";

        setFieldError(newProductNameError, nameError);
        setFieldError(newProductCodeError, codeError);
        setFieldError(sellingPriceError, priceError);
        setFieldError(openingStockError, stockError);
        setInvalidStyle(newProductNameField, !nameError.isEmpty());
        setInvalidStyle(newProductCodeField, !codeError.isEmpty());
        setInvalidStyle(sellingPriceField, !priceError.isEmpty());
        setInvalidStyle(openingStockInputWrap, !stockError.isEmpty());

        newProductPreview.setText(openingStock == null
                ? "Barang baru akan ditambahkan ke daftar barang setelah data valid."
                : "Barang baru akan ditambahkan ke daftar barang dengan stok awal "
                        + openingStock + " pcs.");

        boolean valid = nameError.isEmpty() && codeError.isEmpty()
                && price != null && openingStock != null;
        if (newProductMode) {
            saveButton.setDisable(!valid);
        }
        return valid;
    }

    private void resetForm() {
        showExistingMode();
        quantityField.setText("0");
        newProductNameField.clear();
        newProductCodeField.clear();
        sellingPriceField.clear();
        openingStockField.clear();
        clearServiceMessage();
        updateRestockForm();
    }

    private void setActiveModeButton(Button activeButton) {
        existingModeButton.getStyleClass().remove("active");
        newModeButton.getStyleClass().remove("active");
        if (!activeButton.getStyleClass().contains("active")) {
            activeButton.getStyleClass().add("active");
        }
    }

    private Product findExactProduct(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String query = text.trim();
        return products.stream()
                .filter(product -> product.code().equalsIgnoreCase(query)
                        || product.name().equalsIgnoreCase(query)
                        || formatProduct(product).equalsIgnoreCase(query))
                .findFirst()
                .orElse(null);
    }

    private static boolean matchesProduct(Product product, String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String query = text.trim().toLowerCase(Locale.ROOT);
        return product.code().toLowerCase(Locale.ROOT).contains(query)
                || product.name().toLowerCase(Locale.ROOT).contains(query);
    }

    private static String formatProduct(Product product) {
        return product.code() + " · " + product.name();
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

    private static Long parsePositiveLong(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            long value = Long.parseLong(text.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static String quantityError(String text) {
        if (text == null || text.isBlank()) {
            return "Jumlah wajib diisi dengan angka bulat.";
        }
        try {
            Integer.parseInt(text.trim());
            return "Jumlah harus lebih dari 0.";
        } catch (NumberFormatException exception) {
            return "Masukkan angka bulat yang valid.";
        }
    }

    private static String priceError(String text) {
        if (text == null || text.isBlank()) {
            return "Harga jual wajib diisi.";
        }
        try {
            Long.parseLong(text.trim());
            return "Harga jual harus lebih dari Rp 0.";
        } catch (NumberFormatException exception) {
            return "Masukkan harga jual dalam angka bulat.";
        }
    }

    private static String openingStockError(String text) {
        if (text == null || text.isBlank()) {
            return "Stok awal wajib diisi dengan angka bulat.";
        }
        try {
            Integer.parseInt(text.trim());
            return "Stok awal harus lebih dari 0.";
        } catch (NumberFormatException exception) {
            return "Masukkan stok awal dalam angka bulat.";
        }
    }

    private static boolean isNewProductMovement(StockMovement movement) {
        return "Stok awal barang".equalsIgnoreCase(movement.note());
    }

    private static String formatMovementDate(String timestamp) {
        return MOVEMENT_DATE_FORMAT.format(TimestampParser.parseInstant(timestamp));
    }

    private static void setFieldError(Label label, String message) {
        boolean hasError = !message.isEmpty();
        label.setText(message);
        label.setVisible(hasError);
        label.setManaged(hasError);
    }

    private static void setInvalidStyle(Node node, boolean invalid) {
        node.getStyleClass().remove("stock-field-invalid");
        if (invalid) {
            node.getStyleClass().add("stock-field-invalid");
        }
    }

    private void showServiceMessage(String message, boolean isError) {
        serviceMessageLabel.setText(message);
        serviceMessageLabel.getStyleClass().removeAll("stock-success-message", "stock-error-message");
        serviceMessageLabel.getStyleClass().add(
                isError ? "stock-error-message" : "stock-success-message");
        serviceMessageLabel.setVisible(true);
        serviceMessageLabel.setManaged(true);
    }

    private void clearServiceMessage() {
        serviceMessageLabel.setText("");
        serviceMessageLabel.setVisible(false);
        serviceMessageLabel.setManaged(false);
    }
}
