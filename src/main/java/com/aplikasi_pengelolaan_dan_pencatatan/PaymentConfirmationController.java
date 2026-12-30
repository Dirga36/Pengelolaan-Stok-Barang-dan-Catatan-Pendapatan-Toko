package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItem;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderStatus;
import com.aplikasi_pengelolaan_dan_pencatatan.service.OrderService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.PaymentService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PaymentConfirmationController {

    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.forLanguageTag("id-ID"));

    @FXML
    private Button allFilterButton;

    @FXML
    private Button pendingFilterButton;

    @FXML
    private Button paidFilterButton;

    @FXML
    private Button cancelledFilterButton;

    @FXML
    private Label orderCountLabel;

    @FXML
    private TableView<OrderReceipt> ordersTable;

    @FXML
    private TableColumn<OrderReceipt, String> orderNumberColumn;

    @FXML
    private TableColumn<OrderReceipt, String> createdAtColumn;

    @FXML
    private TableColumn<OrderReceipt, String> totalColumn;

    @FXML
    private TableColumn<OrderReceipt, String> statusColumn;

    @FXML
    private Label noSelectionLabel;

    @FXML
    private VBox detailContent;

    @FXML
    private Label detailOrderNumberLabel;

    @FXML
    private Label detailDateLabel;

    @FXML
    private Label detailStatusLabel;

    @FXML
    private VBox itemsList;

    @FXML
    private Label detailTotalLabel;

    @FXML
    private Label stockStatusLabel;

    @FXML
    private Label serviceMessageLabel;

    @FXML
    private VBox paymentActions;

    @FXML
    private Button confirmPaymentButton;

    @FXML
    private Button cancelOrderButton;

    @FXML
    private Label paidBadge;

    @FXML
    private Label cancelledBadge;

    private final OrderService orderService = new OrderService();
    private final PaymentService paymentService = new PaymentService();
    private OrderStatus currentFilter;
    private OrderReceipt selectedOrder;
    private Runnable onOrderChanged = () -> { };
    private boolean processing;

    @FXML
    private void initialize() {
        ordersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        orderNumberColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().orderNumber()));
        createdAtColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(formatDate(cell.getValue().createdAt())));
        totalColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        IndonesianFormat.formatRupiah(cell.getValue().totalAmount())));
        statusColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(statusLabel(cell.getValue().status())));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            {
                getStyleClass().add("payment-status-cell");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll(
                        "payment-status-pending", "payment-status-paid", "payment-status-cancelled");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add(switch (item) {
                        case "Lunas" -> "payment-status-paid";
                        case "Dibatalkan" -> "payment-status-cancelled";
                        default -> "payment-status-pending";
                    });
                }
            }
        });
        ordersTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldOrder, newOrder) -> showOrderDetail(newOrder));
        refreshOrders(null);
    }

    public void setOnOrderChanged(Runnable onOrderChanged) {
        this.onOrderChanged = onOrderChanged == null ? () -> { } : onOrderChanged;
    }

    @FXML
    private void showAll() {
        setFilter(null, allFilterButton);
    }

    @FXML
    private void showPending() {
        setFilter(OrderStatus.MENUNGGU_PEMBAYARAN, pendingFilterButton);
    }

    @FXML
    private void showPaid() {
        setFilter(OrderStatus.LUNAS, paidFilterButton);
    }

    @FXML
    private void showCancelled() {
        setFilter(OrderStatus.BATAL, cancelledFilterButton);
    }

    @FXML
    private void confirmPayment() {
        if (!canActOnSelectedOrder()) {
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Konfirmasi Pembayaran");
        confirmation.setHeaderText("Pastikan pembayaran sudah diterima");
        confirmation.setContentText("Konfirmasi hanya setelah uang benar-benar diterima.");
        confirmation.getButtonTypes().setAll(
                new ButtonType("Ya, konfirmasi", ButtonType.OK.getButtonData()),
                new ButtonType("Kembali", ButtonType.CANCEL.getButtonData()));
        if (confirmation.showAndWait().filter(button -> button.getButtonData() == ButtonType.OK.getButtonData())
                .isPresent()) {
            executeAction(true);
        }
    }

    @FXML
    private void cancelOrder() {
        if (!canActOnSelectedOrder()) {
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Batalkan Pesanan");
        confirmation.setHeaderText("Batalkan pesanan ini?");
        confirmation.setContentText("Pesanan yang dibatalkan tidak dapat dikonfirmasi pembayarannya.");
        confirmation.getButtonTypes().setAll(
                new ButtonType("Ya, batalkan", ButtonType.OK.getButtonData()),
                new ButtonType("Kembali", ButtonType.CANCEL.getButtonData()));
        if (confirmation.showAndWait().filter(button -> button.getButtonData() == ButtonType.OK.getButtonData())
                .isPresent()) {
            executeAction(false);
        }
    }

    private void setFilter(OrderStatus status, Button activeButton) {
        currentFilter = status;
        for (Button button : List.of(
                allFilterButton, pendingFilterButton, paidFilterButton, cancelledFilterButton)) {
            button.getStyleClass().remove("active");
        }
        activeButton.getStyleClass().add("active");
        refreshOrders(null);
    }

    private void refreshOrders(Long preferredOrderId) {
        try {
            List<OrderReceipt> orders = orderService.listOrders(currentFilter);
            ordersTable.getItems().setAll(orders);
            orderCountLabel.setText(orders.size() + " pesanan");
            if (preferredOrderId != null) {
                orders.stream()
                        .filter(order -> order.id() == preferredOrderId)
                        .findFirst()
                        .ifPresentOrElse(
                                order -> ordersTable.getSelectionModel().select(order),
                                () -> ordersTable.getSelectionModel().clearSelection());
            } else if (!orders.isEmpty()) {
                ordersTable.getSelectionModel().selectFirst();
            } else {
                ordersTable.getSelectionModel().clearSelection();
            }
            if (orders.isEmpty()) {
                showOrderDetail(null);
            }
        } catch (IllegalStateException exception) {
            ordersTable.getItems().clear();
            orderCountLabel.setText("0 pesanan");
            showOrderDetail(null);
            showMessage(indonesianError(exception), true);
        }
    }

    private void showOrderDetail(OrderReceipt order) {
        selectedOrder = order;
        boolean hasSelection = order != null;
        noSelectionLabel.setVisible(!hasSelection);
        noSelectionLabel.setManaged(!hasSelection);
        detailContent.setVisible(hasSelection);
        detailContent.setManaged(hasSelection);
        clearMessage();
        if (!hasSelection) {
            return;
        }

        detailOrderNumberLabel.setText(order.orderNumber());
        detailDateLabel.setText("Dibuat " + formatDate(order.createdAt()));
        detailStatusLabel.setText(statusLabel(order.status()));
        detailStatusLabel.getStyleClass().removeAll(
                "payment-status-pending", "payment-status-paid", "payment-status-cancelled");
        detailStatusLabel.getStyleClass().add(switch (order.status()) {
            case MENUNGGU_PEMBAYARAN -> "payment-status-pending";
            case LUNAS -> "payment-status-paid";
            case BATAL -> "payment-status-cancelled";
        });
        detailTotalLabel.setText(IndonesianFormat.formatRupiah(order.totalAmount()));
        renderStockStatus(order.status());
        renderActionState(order.status());

        try {
            renderItems(orderService.getOrderItems(order.id()));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            itemsList.getChildren().setAll(createEmptyItemMessage("Rincian pesanan gagal dimuat."));
            showMessage(indonesianError(exception), true);
        }
    }

    private void renderItems(List<OrderItem> items) {
        itemsList.getChildren().clear();
        if (items.isEmpty()) {
            itemsList.getChildren().add(createEmptyItemMessage("Pesanan ini tidak memiliki rincian barang."));
            return;
        }
        for (OrderItem item : items) {
            Label name = new Label(item.productName());
            name.setWrapText(true);
            name.getStyleClass().add("payment-item-name");
            Label quantity = new Label(item.quantity() + " × " + IndonesianFormat.formatRupiah(item.unitPrice()));
            quantity.getStyleClass().add("payment-item-muted");
            VBox itemInfo = new VBox(4, name, quantity);
            HBox.setHgrow(itemInfo, Priority.ALWAYS);
            Label subtotal = new Label(IndonesianFormat.formatRupiah(item.subtotal()));
            subtotal.getStyleClass().add("payment-item-subtotal");
            HBox row = new HBox(10, itemInfo, subtotal);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("payment-item-row");
            itemsList.getChildren().add(row);
        }
    }

    private void renderStockStatus(OrderStatus status) {
        stockStatusLabel.setText(switch (status) {
            case MENUNGGU_PEMBAYARAN ->
                    "Stok akan dicek ulang saat pembayaran dikonfirmasi. Stok hanya dipotong jika tersedia.";
            case LUNAS -> "Stok telah dicek dan dipotong saat pembayaran berhasil dikonfirmasi.";
            case BATAL -> "Stok tidak dipotong untuk pesanan yang dibatalkan.";
        });
    }

    private void renderActionState(OrderStatus status) {
        boolean pending = status == OrderStatus.MENUNGGU_PEMBAYARAN;
        boolean paid = status == OrderStatus.LUNAS;
        paymentActions.setVisible(pending);
        paymentActions.setManaged(pending);
        paidBadge.setVisible(paid);
        paidBadge.setManaged(paid);
        cancelledBadge.setVisible(status == OrderStatus.BATAL);
        cancelledBadge.setManaged(status == OrderStatus.BATAL);
        confirmPaymentButton.setDisable(!pending || processing);
        cancelOrderButton.setDisable(!pending || processing);
    }

    private void executeAction(boolean confirmPayment) {
        if (!canActOnSelectedOrder() || processing) {
            return;
        }
        long orderId = selectedOrder.id();
        processing = true;
        renderActionState(selectedOrder.status());
        clearMessage();

        Task<OrderReceipt> action = new Task<>() {
            @Override
            protected OrderReceipt call() {
                return confirmPayment
                        ? paymentService.confirmPayment(orderId)
                        : orderService.cancelOrder(orderId);
            }
        };
        action.setOnSucceeded(event -> {
            processing = false;
            refreshOrders(orderId);
            String successMessage = confirmPayment
                    ? "Pembayaran berhasil dikonfirmasi. Pesanan sekarang berstatus Lunas."
                    : "Pesanan berhasil dibatalkan.";
            String badgeWarning = refreshBadgeError();
            showMessage(badgeWarning == null ? successMessage : successMessage + " " + badgeWarning,
                    badgeWarning != null);
        });
        action.setOnFailed(event -> {
            processing = false;
            refreshOrders(orderId);
            String errorMessage = indonesianError(action.getException());
            String badgeWarning = refreshBadgeError();
            showMessage(badgeWarning == null ? errorMessage : errorMessage + " " + badgeWarning, true);
        });
        Thread worker = new Thread(action, "payment-confirmation-action");
        worker.setDaemon(true);
        worker.start();
    }

    private boolean canActOnSelectedOrder() {
        return !processing && selectedOrder != null
                && selectedOrder.status() == OrderStatus.MENUNGGU_PEMBAYARAN;
    }

    private String refreshBadgeError() {
        try {
            onOrderChanged.run();
            return null;
        } catch (IllegalStateException exception) {
            return "Badge pembayaran gagal diperbarui: " + indonesianError(exception);
        }
    }

    private void showMessage(String message, boolean error) {
        serviceMessageLabel.setText(message);
        serviceMessageLabel.getStyleClass().removeAll(
                "payment-error-message", "payment-success-message");
        serviceMessageLabel.getStyleClass().add(error ? "payment-error-message" : "payment-success-message");
        serviceMessageLabel.setVisible(true);
        serviceMessageLabel.setManaged(true);
    }

    private void clearMessage() {
        serviceMessageLabel.setText("");
        serviceMessageLabel.setVisible(false);
        serviceMessageLabel.setManaged(false);
    }

    private static Label createEmptyItemMessage(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("payment-empty-message");
        return label;
    }

    private static String formatDate(String value) {
        if (value == null || value.isBlank()) {
            return "Tanggal tidak tersedia";
        }
        try {
            return LocalDateTime.parse(value.replace(' ', 'T')).format(DISPLAY_DATE);
        } catch (java.time.format.DateTimeParseException exception) {
            return value;
        }
    }

    private static String statusLabel(OrderStatus status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu Pembayaran";
            case LUNAS -> "Lunas";
            case BATAL -> "Dibatalkan";
        };
    }

    private static String indonesianError(Throwable exception) {
        if (exception == null || exception.getMessage() == null || exception.getMessage().isBlank()) {
            return "Terjadi kesalahan saat memproses pesanan. Silakan coba lagi.";
        }
        String message = exception.getMessage();
        if (message.startsWith("Pesanan berstatus")) {
            return "Status pesanan sudah berubah. Muat ulang daftar dan periksa kembali sebelum melanjutkan.";
        }
        return message;
    }
}
