package com.aplikasi_pengelolaan_dan_pencatatan.model;

import java.time.YearMonth;

public record MonthlyIncomeReport(YearMonth period, long totalIncome, long paidTransactionCount) {
}
