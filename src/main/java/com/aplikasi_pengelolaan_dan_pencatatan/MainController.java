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

public class MainController {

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
            showDashboardError();
        }
    }

    @FXML
    private void showStock() {
        showPage("Tambah Stok", "Tambah Stok Barang",
                "Formulir dan riwayat penambahan stok akan ditampilkan di sini.", stockButton);
    }

    @FXML
    private void showOrders() {
        showPage("Catat Pesanan", "Catat Pesanan",
                "Formulir pencatatan pesanan akan ditampilkan di sini.", orderButton);
    }

    @FXML
    private void showPayments() {
        showPage("Konfirmasi Pembayaran", "Konfirmasi Pembayaran",
                "Daftar pesanan yang menunggu pembayaran akan ditampilkan di sini.", paymentButton);
    }

    @FXML
    private void showIncome() {
        showPage("Laporan Pendapatan", "Laporan Pendapatan",
                "Laporan pendapatan toko akan ditampilkan di sini.", incomeButton);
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

    private void showDashboardError() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ringkasan Toko");
        alert.setHeaderText("Layar ringkasan tidak dapat dibuka");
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
