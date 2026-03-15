import React, { useState, useEffect } from 'react';
import './App.css';
import UploadZone from './components/UploadZone';

function App() {
  const [transactions, setTransactions] = useState([]);
  const [monthlySummary, setMonthlySummary] = useState({});
  const [selectedYear, setSelectedYear] = useState(new Date().getFullYear());
  const [selectedMonth, setSelectedMonth] = useState(new Date().getMonth() + 1); // Months are 1-indexed for API

  const handleFileUpload = async (file) => {
    const formData = new FormData();
    formData.append('file', file);

    try {
      const response = await fetch('/api/transactions/upload', {
        method: 'POST',
        body: formData,
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(`Upload failed: ${response.statusText} - ${errorText}`);
      }

      // After successful upload, refetch transactions and summary for the currently selected month/year
      fetchTransactionsForMonth(selectedYear, selectedMonth);
      fetchMonthlySummary(selectedYear, selectedMonth);
      alert('File uploaded and transactions processed successfully!');
    } catch (error) {
      console.error('Error uploading file:', error);
      alert(`File upload failed: ${error.message}`);
    }
  };

  // Fetches the list of transactions for a given month and year
  const fetchTransactionsForMonth = async (year, month) => {
    try {
      const response = await fetch(`/api/transactions/monthly?year=${year}&month=${month}`);
      if (!response.ok) {
        // Handle cases where there might be no data for the month gracefully
        if (response.status === 404 || response.status === 200 && response.headers.get('content-length') === '0') {
           setTransactions([]); // No transactions for this month
           return;
        }
        throw new Error(`Failed to fetch transactions: ${response.statusText}`);
      }
      const data = await response.json();
      setTransactions(data);
    } catch (error) {
      console.error('Error fetching transactions:', error);
      setTransactions([]); // Clear transactions on error
    }
  };

  // Fetches the monthly summary (total debit/credit)
  const fetchMonthlySummary = async (year, month) => {
    try {
      const response = await fetch(`/api/transactions/monthly/summary?year=${year}&month=${month}`);
      if (!response.ok) {
         // Handle cases where there might be no data for the month gracefully
        if (response.status === 404 || response.status === 200 && response.headers.get('content-length') === '0') {
           setMonthlySummary({}); // No summary data for this month
           return;
        }
        throw new Error(`Failed to fetch summary: ${response.statusText}`);
      }
      const data = await response.json();
      setMonthlySummary(data);
    } catch (error) {
      console.error('Error fetching monthly summary:', error);
      setMonthlySummary({}); // Clear summary on error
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

  // Effect to fetch data when year or month changes, or on initial load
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
          )}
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
                    {/* Display formatted currency */}
                    <td>₹{tx.debit ? tx.debit.toFixed(2) : '0.00'}</td>
                    <td>₹{tx.credit ? tx.credit.toFixed(2) : '0.00'}</td>
                    <td>₹{tx.balance ? tx.balance.toFixed(2) : '0.00'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <p>No transactions to display for the selected month. Upload a statement or select a different month.</p>
          )}
        </section>
      </main>
    </div>
  );
}

export default App;
