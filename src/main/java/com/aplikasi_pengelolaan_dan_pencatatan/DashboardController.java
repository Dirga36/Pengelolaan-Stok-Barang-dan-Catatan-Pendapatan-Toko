package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.MovementType;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderStatus;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;
import com.aplikasi_pengelolaan_dan_pencatatan.service.IncomeReportService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.OrderService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.StockMovementService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import com.aplikasi_pengelolaan_dan_pencatatan.util.TimestampParser;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntConsumer;

public class DashboardController {

    private static final int ACTIVITY_LIMIT = 8;
    private static final DateTimeFormatter ACTIVITY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
                    .withZone(ZoneId.systemDefault());

    @FXML
    private Label monthlyIncomeValue;

    @FXML
    private Label paidTransactionsValue;

    @FXML
    private Label pendingPaymentsValue;

    @FXML
    private TableView<ActivityRow> activityTable;

    @FXML
    private TableColumn<ActivityRow, String> dateColumn;

    @FXML
    private TableColumn<ActivityRow, String> activityColumn;

    @FXML
    private TableColumn<ActivityRow, String> detailColumn;

    @FXML
    private TableColumn<ActivityRow, String> amountColumn;

    @FXML
    private Button addStockButton;

    @FXML
    private Button recordOrderButton;

    @FXML
    private Button confirmPaymentButton;

    @FXML
    private Button incomeReportButton;

    private final IncomeReportService incomeReportService = new IncomeReportService();
    private final OrderService orderService = new OrderService();
    private final StockMovementService stockMovementService = new StockMovementService();

    private Runnable addStockAction;
    private Runnable recordOrderAction;
    private Runnable confirmPaymentAction;
    private Runnable incomeReportAction;
    private IntConsumer pendingPaymentsAction;

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().date()));
        activityColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().activity()));
        detailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().detail()));
        amountColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().amount()));

        addStockButton.setOnAction(event -> addStockAction.run());
        recordOrderButton.setOnAction(event -> recordOrderAction.run());
        confirmPaymentButton.setOnAction(event -> confirmPaymentAction.run());
        incomeReportButton.setOnAction(event -> incomeReportAction.run());
    }

    public void setNavigationActions(
            Runnable addStockAction,
            Runnable recordOrderAction,
            Runnable confirmPaymentAction,
            Runnable incomeReportAction,
            IntConsumer pendingPaymentsAction) {
        this.addStockAction = Objects.requireNonNull(addStockAction);
        this.recordOrderAction = Objects.requireNonNull(recordOrderAction);
        this.confirmPaymentAction = Objects.requireNonNull(confirmPaymentAction);
        this.incomeReportAction = Objects.requireNonNull(incomeReportAction);
        this.pendingPaymentsAction = Objects.requireNonNull(pendingPaymentsAction);
    }

    public void refresh() {
        monthlyIncomeValue.setText("—");
        paidTransactionsValue.setText("—");
        pendingPaymentsValue.setText("—");
        activityTable.getItems().clear();

        try {
            var report = incomeReportService.getMonthlyReport(YearMonth.now());
            List<OrderReceipt> pendingOrders = orderService.listOrders(OrderStatus.MENUNGGU_PEMBAYARAN);
            List<OrderReceipt> paidOrders = orderService.listOrders(OrderStatus.LUNAS);
            List<StockMovement> movements = stockMovementService.getRecentMovements(50);
            List<ActivityRow> activities = combineActivities(movements, paidOrders);

            monthlyIncomeValue.setText(IndonesianFormat.formatRupiah(report.totalIncome()));
            paidTransactionsValue.setText(IndonesianFormat.formatAngka(report.paidTransactionCount()));
            pendingPaymentsValue.setText(IndonesianFormat.formatAngka(pendingOrders.size()));
            activityTable.setItems(FXCollections.observableArrayList(activities));
            pendingPaymentsAction.accept(pendingOrders.size());
        } catch (IllegalStateException exception) {
            showLoadError();
        }
    }

    private static List<ActivityRow> combineActivities(
            List<StockMovement> movements, List<OrderReceipt> paidOrders) {
        List<ActivityRow> activities = new ArrayList<>();
        for (StockMovement movement : movements) {
            if (movement.type() == MovementType.MASUK) {
                Instant happenedAt = TimestampParser.parseInstant(movement.createdAt());
                activities.add(new ActivityRow(
                        happenedAt,
                        ACTIVITY_DATE_FORMAT.format(happenedAt),
                        "Barang masuk",
                        movement.productName() + " · " + movement.quantity() + " unit",
                        "—"));
            }
        }
        for (OrderReceipt order : paidOrders) {
            if (order.paidAt() != null) {
                Instant happenedAt = TimestampParser.parseInstant(order.paidAt());
                activities.add(new ActivityRow(
                        happenedAt,
                        ACTIVITY_DATE_FORMAT.format(happenedAt),
                        "Transaksi lunas",
                        order.orderNumber(),
                        IndonesianFormat.formatRupiah(order.totalAmount())));
            }
        }
        activities.sort(Comparator.comparing(ActivityRow::happenedAt).reversed());
        return activities.stream().limit(ACTIVITY_LIMIT).toList();
    }

    private static void showLoadError() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ringkasan Toko");
        alert.setHeaderText("Data belum dapat dimuat");
        alert.setContentText(
                "Ringkasan toko tidak dapat diperbarui. Periksa koneksi basis data, lalu buka kembali layar ini.");
        alert.showAndWait();
    }

    private record ActivityRow(
            Instant happenedAt, String date, String activity, String detail, String amount) {
    }
}
