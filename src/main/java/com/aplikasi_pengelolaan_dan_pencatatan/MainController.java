package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderStatus;
import com.aplikasi_pengelolaan_dan_pencatatan.service.OrderService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MainController {

    private static final Logger LOGGER = Logger.getLogger(MainController.class.getName());

    @FXML
    private StackPane contentHost;

    @FXML
    private Label breadcrumbLabel;

    @FXML
    private Label dateLabel;

    @FXML
    private Label paymentBadge;

    @FXML
    private Button overviewButton;

    @FXML
    private Button stockButton;

    @FXML
    private Button orderButton;

    @FXML
    private Button paymentButton;

    @FXML
    private Button incomeButton;

    private final OrderService orderService = new OrderService();

    @FXML
    private void initialize() {
        dateLabel.setText(IndonesianFormat.formatTanggal(LocalDate.now()));
        showOverview();
    }

    @FXML
    private void showOverview() {
        breadcrumbLabel.setText("Ringkasan");
        setActiveButton(overviewButton);
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("DashboardView.fxml"));
            Parent dashboard = loader.load();
            DashboardController dashboardController = loader.getController();
            dashboardController.setNavigationActions(
                    this::showStock,
                    this::showOrders,
                    this::showPayments,
                    this::showIncome,
                    this::updatePaymentBadge);
            contentHost.getChildren().setAll(dashboard);
            dashboardController.refresh();
        } catch (IOException exception) {
            showDashboardError(exception);
        }
    }

    @FXML
    private void showStock() {
        breadcrumbLabel.setText("Tambah Stok");
        setActiveButton(stockButton);
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("StockInView.fxml"));
            Parent stockView = loader.load();
            contentHost.getChildren().setAll(stockView);
        } catch (IOException exception) {
            showLoadError("StockInView.fxml", "Tambah Stok Barang", "Layar tambah stok tidak dapat dibuka",
                    exception);
        }
    }

    @FXML
    private void showOrders() {
        breadcrumbLabel.setText("Catat Pesanan");
        setActiveButton(orderButton);
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("OrderCreateView.fxml"));
            Parent orderView = loader.load();
            OrderCreateController orderController = loader.getController();
            orderController.setOnOrderSaved(this::refreshSidebarBadge);
            contentHost.getChildren().setAll(orderView);
        } catch (IOException exception) {
            showLoadError("OrderCreateView.fxml", "Catat Pesanan Pelanggan",
                    "Layar catat pesanan tidak dapat dibuka", exception);
        }
    }

    @FXML
    private void showPayments() {
        breadcrumbLabel.setText("Konfirmasi Pembayaran");
        setActiveButton(paymentButton);
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("PaymentConfirmationView.fxml"));
            Parent paymentView = loader.load();
            PaymentConfirmationController paymentController = loader.getController();
            paymentController.setOnOrderChanged(this::refreshSidebarBadge);
            contentHost.getChildren().setAll(paymentView);
        } catch (IOException exception) {
            showLoadError("PaymentConfirmationView.fxml", "Konfirmasi Pembayaran",
                    "Layar konfirmasi pembayaran tidak dapat dibuka", exception);
        }
    }

    @FXML
    private void showIncome() {
        breadcrumbLabel.setText("Laporan Pendapatan");
        setActiveButton(incomeButton);
        try {
            Parent reportView = FXMLLoader.load(
                    MainController.class.getResource("ReportView.fxml"));
            contentHost.getChildren().setAll(reportView);
        } catch (IOException exception) {
            showLoadError("ReportView.fxml", "Laporan Pendapatan", "Layar laporan tidak dapat dibuka", exception);
        }
    }

    public void refreshSidebarBadge() {
        int pendingPayments = orderService.listOrders(OrderStatus.MENUNGGU_PEMBAYARAN).size();
        updatePaymentBadge(pendingPayments);
    }

    private void updatePaymentBadge(int pendingPayments) {
        paymentBadge.setText(Integer.toString(pendingPayments));
        boolean hasPendingPayments = pendingPayments > 0;
        paymentBadge.setVisible(hasPendingPayments);
        paymentBadge.setManaged(hasPendingPayments);
    }

    private void showDashboardError(IOException exception) {
        showLoadError("DashboardView.fxml", "Ringkasan Toko", "Layar ringkasan tidak dapat dibuka", exception);
    }

    private void showLoadError(String resource, String title, String header, IOException exception) {
        LOGGER.log(Level.SEVERE, "Could not load FXML resource " + resource, exception);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(
                "Silakan tutup dan buka kembali aplikasi. Jika masalah berlanjut, hubungi pengelola aplikasi.");
        alert.showAndWait();
    }

    private void showPage(String breadcrumb, String title, String description, Button activeButton) {
        breadcrumbLabel.setText(breadcrumb);
        setActiveButton(activeButton);

        Label eyebrow = new Label(breadcrumb.toUpperCase(java.util.Locale.forLanguageTag("id-ID")));
        eyebrow.getStyleClass().add("page-eyebrow");

        Label heading = new Label(title);
        heading.getStyleClass().add("page-title");

        Label supportingText = new Label(description);
        supportingText.getStyleClass().add("page-description");

        Label placeholderTitle = new Label("Area konten sementara");
        placeholderTitle.getStyleClass().add("placeholder-title");

        Label placeholderDescription = new Label(
                "Navigasi dan area kerja siap untuk layar fitur ini.");
        placeholderDescription.getStyleClass().add("placeholder-description");

        VBox placeholder = new VBox(8, placeholderTitle, placeholderDescription);
        placeholder.setAlignment(Pos.CENTER_LEFT);
        placeholder.setMinHeight(240);
        placeholder.getStyleClass().add("placeholder-card");
        VBox.setVgrow(placeholder, javafx.scene.layout.Priority.ALWAYS);

        VBox pageHeading = new VBox(4, eyebrow, heading, supportingText);
        VBox page = new VBox(18, pageHeading, placeholder);
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        page.getStyleClass().add("page-content");
        contentHost.getChildren().setAll(page);
    }

    private void setActiveButton(Button activeButton) {
        for (Button button : List.of(
                overviewButton, stockButton, orderButton, paymentButton, incomeButton)) {
            button.getStyleClass().remove("active");
        }
        activeButton.getStyleClass().add("active");
    }
}
