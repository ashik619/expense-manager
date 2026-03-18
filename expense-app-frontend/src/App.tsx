import React, { useState, useEffect } from 'react';
import UploadZone from './components/UploadZone';
import { getMonthlyTransactions, getMonthlySummary } from './api/api';

function App() {
  const [transactions, setTransactions] = useState([]);
  const [monthlySummary, setMonthlySummary] = useState({});
  const [selectedYear, setSelectedYear] = useState(new Date().getFullYear());
  const [selectedMonth, setSelectedMonth] = useState(new Date().getMonth() + 1); // Months are 1-indexed for API

  const handleFileUpload = async (file) => {
    try {
      alert('File uploaded successfully!');
    } catch (error) {
      console.error('Error uploading file:', error);
      alert(`File upload failed: ${error.message}`);
    }
  };

  const fetchTransactionsForMonth = async (year, month) => {
    try {
      const data = await getMonthlyTransactions(year, month);
      setTransactions(data);
    } catch (error) {
      console.error('Error fetching transactions:', error);
      setTransactions([]);
    }
  };

  const fetchMonthlySummary = async (year, month) => {
    try {
      const data = await getMonthlySummary(year, month);
      setMonthlySummary(data);
    } catch (error) {
      console.error('Error fetching monthly summary:', error);
      setMonthlySummary({});
    }
  };

  const handleMonthYearChange = (event) => {
    const { name, value } = event.target;
    if (name === 'year') {
      setSelectedYear(parseInt(value, 10));
    } else if (name === 'month') {
      setSelectedMonth(parseInt(value, 10));
    }
  };

  useEffect(() => {
    fetchTransactionsForMonth(selectedYear, selectedMonth);
    fetchMonthlySummary(selectedYear, selectedMonth);
  }, [selectedYear, selectedMonth]);

  return (
    <div className="App">
      <header className="App-header">
        <h1>Expense Manager</h1>
      </header>
      <main>
        <section>
          <h2>Upload Statement</h2>
          <UploadZone onFileUpload={handleFileUpload} />
        </section>

        <section>
          <h2>Monthly Summary</h2>
          <div>
            <label htmlFor="year-select">Year: </label>
            <select id="year-select" name="year" value={selectedYear} onChange={handleMonthYearChange}>
              {[...Array(6)].map((_, i) => {
                const year = new Date().getFullYear() - 5 + i;
                return <option key={year} value={year}>{year}</option>;
              })}
            </select>
            <label htmlFor="month-select"> Month: </label>
            <select id="month-select" name="month" value={selectedMonth} onChange={handleMonthYearChange}>
              {[...Array(12)].map((_, i) => {
                const monthNum = i + 1;
                const monthName = new Date(0, i).toLocaleString('en-US', { month: 'long' });
                return <option key={monthNum} value={monthNum}>{monthName}</option>;
              })}
            </select>
          </div>

          {Object.keys(monthlySummary).length > 0 ? (
            <div>
              <p>Total Debit: ₹{monthlySummary.totalDebit?.toFixed(2)}</p>
              <p>Total Credit: ₹{monthlySummary.totalCredit?.toFixed(2)}</p>
            </div>
          ) : (
            <p>No summary data available for the selected month.</p>
          ) }
        </section>

        <section>
          <h2>Transactions for {new Date(selectedYear, selectedMonth - 1).toLocaleString('en-US', { month: 'long' })} {selectedYear}</h2>
          {transactions.length > 0 ? (
            <table>
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Particulars</th>
                  <th>Debit</th>
                  <th>Credit</th>
                  <th>Balance</th>
                </tr>
              </thead>
              <tbody>
                {transactions.map((tx, index) => (
                  <tr key={index}>
                    <td>{tx.transactionDate}</td>
                    <td>{tx.particulars}</td>
                    <td>₹{tx.debit ? tx.debit.toFixed(2) : '0.00'}</td>
                    <td>₹{tx.credit ? tx.credit.toFixed(2) : '0.00'}</td>
                    <td>₹{tx.balance ? tx.balance.toFixed(2) : '0.00'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <p>No transactions to display for the selected month. Upload a statement or select a different month.</p>
          ) }
        </section>
      </main>
    </div>
  );
}

export default App;
