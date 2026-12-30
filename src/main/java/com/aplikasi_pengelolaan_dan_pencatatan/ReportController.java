package com.aplikasi_pengelolaan_dan_pencatatan;

import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItem;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;
import com.aplikasi_pengelolaan_dan_pencatatan.service.IncomeReportService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.OrderService;
import com.aplikasi_pengelolaan_dan_pencatatan.service.StockMovementService;
import com.aplikasi_pengelolaan_dan_pencatatan.util.IndonesianFormat;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class ReportController {

    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", INDONESIAN);

    @FXML
    private ComboBox<Month> monthSelector;

    @FXML
    private ComboBox<Integer> yearSelector;

    @FXML
    private Label incomeValue;

    @FXML
    private Label transactionCountValue;

    @FXML
    private Label periodLabel;

    @FXML
    private Label serviceMessageLabel;

    @FXML
    private Button paidTabButton;

    @FXML
    private Button stockTabButton;

    @FXML
    private TableView<PaidOrderRow> paidOrdersTable;

    @FXML
    private TableColumn<PaidOrderRow, String> paidDateColumn;

    @FXML
    private TableColumn<PaidOrderRow, String> orderIdColumn;

    @FXML
    private TableColumn<PaidOrderRow, String> itemSummaryColumn;

    @FXML
    private TableColumn<PaidOrderRow, String> paidTotalColumn;

    @FXML
    private TableColumn<PaidOrderRow, String> paidStatusColumn;

    @FXML
    private TableView<StockMovement> stockMovementsTable;

    @FXML
    private TableColumn<StockMovement, String> movementDateColumn;

    @FXML
    private TableColumn<StockMovement, String> productNameColumn;

    @FXML
    private TableColumn<StockMovement, String> movementTypeColumn;

    @FXML
    private TableColumn<StockMovement, String> quantityColumn;

    @FXML
    private TableColumn<StockMovement, String> movementNoteColumn;

    private final IncomeReportService incomeReportService = new IncomeReportService();
    private final OrderService orderService = new OrderService();
    private final StockMovementService stockMovementService = new StockMovementService();

    @FXML
    private void initialize() {
        monthSelector.setItems(FXCollections.observableArrayList(Month.values()));
        monthSelector.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Month month) {
                if (month == null) {
                    return "";
                }
                String name = month.getDisplayName(TextStyle.FULL, INDONESIAN);
                return name.substring(0, 1).toUpperCase(INDONESIAN) + name.substring(1);
            }

            @Override
            public Month fromString(String value) {
                return java.util.Arrays.stream(Month.values())
                        .filter(month -> toString(month).equalsIgnoreCase(value))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Nama bulan tidak valid."));
            }
        });

        int currentYear = Year.now().getValue();
        yearSelector.setItems(FXCollections.observableArrayList(
                java.util.stream.IntStream.rangeClosed(2000, currentYear)
                        .boxed()
                        .sorted(java.util.Comparator.reverseOrder())
                        .toList()));
        monthSelector.setValue(Month.from(java.time.LocalDate.now()));
        yearSelector.setValue(currentYear);

        paidDateColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().paidDate()));
        orderIdColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().orderNumber()));
        itemSummaryColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().itemSummary()));
        paidTotalColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        IndonesianFormat.formatRupiah(cell.getValue().totalAmount())));
        paidStatusColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty("Lunas"));

        movementDateColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(formatDate(cell.getValue().createdAt())));
        productNameColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().productName()));
        movementTypeColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().type().name()));
        quantityColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        IndonesianFormat.formatAngka(cell.getValue().quantity())));
        movementNoteColumn.setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(movementDescription(cell.getValue())));

        refreshReport();
    }

    @FXML
    private void refreshReport() {
        Month month = monthSelector.getValue();
        Integer year = yearSelector.getValue();
        if (month == null || year == null) {
            showMessage("Pilih bulan dan tahun untuk menampilkan laporan.", true);
            return;
        }

        YearMonth period = YearMonth.of(year, month);
        try {
            var report = incomeReportService.getMonthlyReport(period);
            List<OrderReceipt> paidOrders = incomeReportService.getPaidOrders(period);
            List<PaidOrderRow> paidRows = paidOrders.stream()
                    .map(this::toPaidOrderRow)
                    .toList();
            List<StockMovement> movements = stockMovementService.getMovements(period);

            incomeValue.setText(IndonesianFormat.formatRupiah(report.totalIncome()));
            transactionCountValue.setText(IndonesianFormat.formatAngka(report.paidTransactionCount()));
            periodLabel.setText(monthSelector.getConverter().toString(month) + " " + year);
            paidOrdersTable.getItems().setAll(paidRows);
            stockMovementsTable.getItems().setAll(movements);
            clearMessage();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            incomeValue.setText("—");
            transactionCountValue.setText("—");
            periodLabel.setText(monthSelector.getConverter().toString(month) + " " + year);
            paidOrdersTable.getItems().clear();
            stockMovementsTable.getItems().clear();
            showMessage(errorMessage(exception), true);
        }
    }

    @FXML
    private void showPaidTransactions() {
        setActiveTab(paidTabButton);
        paidOrdersTable.setVisible(true);
        paidOrdersTable.setManaged(true);
        stockMovementsTable.setVisible(false);
        stockMovementsTable.setManaged(false);
    }

    @FXML
    private void showStockMovements() {
        setActiveTab(stockTabButton);
        paidOrdersTable.setVisible(false);
        paidOrdersTable.setManaged(false);
        stockMovementsTable.setVisible(true);
        stockMovementsTable.setManaged(true);
    }

    private PaidOrderRow toPaidOrderRow(OrderReceipt order) {
        List<OrderItem> items = orderService.getOrderItems(order.id());
        String itemSummary = items.stream()
                .map(item -> item.productName() + " (" + item.quantity() + ")")
                .collect(Collectors.joining(" · "));
        return new PaidOrderRow(
                formatDate(order.paidAt()),
                order.orderNumber(),
                itemSummary,
                order.totalAmount());
    }

    private static String movementDescription(StockMovement movement) {
        return List.of(movement.reference(), movement.note()).stream()
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" · "));
    }

    private static String formatDate(String value) {
        if (value == null || value.isBlank()) {
            return "Tanggal tidak tersedia";
        }
        try {
            return Instant.parse(value).atZone(ZoneId.systemDefault()).format(DISPLAY_DATE);
        } catch (java.time.format.DateTimeParseException exception) {
            try {
                return LocalDateTime.parse(value.replace(' ', 'T')).format(DISPLAY_DATE);
            } catch (java.time.format.DateTimeParseException ignored) {
                return value;
            }
        }
    }

    private void setActiveTab(Button activeButton) {
        paidTabButton.getStyleClass().remove("active");
        stockTabButton.getStyleClass().remove("active");
        activeButton.getStyleClass().add("active");
    }

    private void showMessage(String message, boolean error) {
        serviceMessageLabel.setText(message);
        serviceMessageLabel.getStyleClass().removeAll("report-error-message", "report-info-message");
        serviceMessageLabel.getStyleClass().add(error ? "report-error-message" : "report-info-message");
        serviceMessageLabel.setVisible(true);
        serviceMessageLabel.setManaged(true);
    }

    private void clearMessage() {
        serviceMessageLabel.setText("");
        serviceMessageLabel.setVisible(false);
        serviceMessageLabel.setManaged(false);
    }

    private static String errorMessage(RuntimeException exception) {
        if (exception.getMessage() == null || exception.getMessage().isBlank()) {
            return "Laporan tidak dapat dimuat. Silakan coba kembali.";
        }
        return exception.getMessage();
    }

    private record PaidOrderRow(String paidDate, String orderNumber, String itemSummary, long totalAmount) {
    }
}
