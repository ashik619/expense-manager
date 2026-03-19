import React, { useState, useEffect } from 'react';
import {
  Container,
  Box,
  Paper,
  Typography,
  Select,
  MenuItem,
  FormControl,
  InputLabel,
  Card,
  CardContent,
  AppBar,
  Toolbar,
  type SelectChangeEvent,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogContentText,
  DialogActions,
  Button,
  Snackbar,
  Alert,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { DataGrid, type GridColDef } from '@mui/x-data-grid';
import UploadZone from './components/UploadZone';
import { getMonthlyTransactions, getMonthlySummary, deleteMonthTransactions } from './api/api';

interface Transaction {
  id?: number;
  transactionDate: string;
  particulars: string;
  merchant?: string;
  debit?: number;
  credit?: number;
  balance?: number;
}

interface MonthlySummary {
  totalDebit?: number;
  totalCredit?: number;
}

function App() {
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [monthlySummary, setMonthlySummary] = useState<MonthlySummary>({});
  const [selectedYear, setSelectedYear] = useState(new Date().getFullYear());
  const [selectedMonth, setSelectedMonth] = useState(new Date().getMonth() + 1);
  const [openDeleteDialog, setOpenDeleteDialog] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({
    open: false,
    message: '',
    severity: 'success',
  });

  const handleFileUpload = async (_file: File) => {
    try {
      alert('File uploaded successfully!');
    } catch (error) {
      console.error('Error uploading file:', error);
      const errorMessage = error instanceof Error ? error.message : 'Unknown error';
      alert(`File upload failed: ${errorMessage}`);
    }
  };

  const fetchTransactionsForMonth = async (year: number, month: number) => {
    try {
      const data = await getMonthlyTransactions(year, month);
      // Add id field to each transaction for DataGrid
      const transformedData = data.map((tx: Transaction, index: number) => ({
        ...tx,
        id: tx.id || index + 1,
      }));
      setTransactions(transformedData);
    } catch (error) {
      console.error('Error fetching transactions:', error);
      setTransactions([]);
    }
  };

  const fetchMonthlySummary = async (year: number, month: number) => {
    try {
      const data = await getMonthlySummary(year, month);
      setMonthlySummary(data);
    } catch (error) {
      console.error('Error fetching monthly summary:', error);
      setMonthlySummary({});
    }
  };

  const handleYearChange = (event: SelectChangeEvent<number>) => {
    setSelectedYear(Number(event.target.value));
  };

  const handleMonthChange = (event: SelectChangeEvent<number>) => {
    setSelectedMonth(Number(event.target.value));
  };

  const handleOpenDeleteDialog = () => {
    setOpenDeleteDialog(true);
  };

  const handleCloseDeleteDialog = () => {
    setOpenDeleteDialog(false);
  };

  const handleDeleteMonthTransactions = async () => {
    setIsDeleting(true);
    try {
      await deleteMonthTransactions(selectedYear, selectedMonth);
      setSnackbar({ open: true, message: 'Transactions deleted successfully', severity: 'success' });
      setOpenDeleteDialog(false);
      // Refresh transactions and summary
      await fetchTransactionsForMonth(selectedYear, selectedMonth);
      await fetchMonthlySummary(selectedYear, selectedMonth);
    } catch (error) {
      console.error('Error deleting transactions:', error);
      setSnackbar({ open: true, message: 'Failed to delete transactions', severity: 'error' });
    } finally {
      setIsDeleting(false);
    }
  };

  const handleCloseSnackbar = () => {
    setSnackbar({ ...snackbar, open: false });
  };

  useEffect(() => {
    fetchTransactionsForMonth(selectedYear, selectedMonth);
    fetchMonthlySummary(selectedYear, selectedMonth);
  }, [selectedYear, selectedMonth]);

  const columns: GridColDef[] = [
    { field: 'transactionDate', headerName: 'Date', width: 120 },
    { field: 'merchant', headerName: 'Merchant', width: 150, flex: 0.75 },
    {
      field: 'debit',
      headerName: 'Debit',
      width: 120,
      valueGetter: (value: number | undefined) => {
        return value ? `₹${value.toFixed(2)}` : '₹0.00';
      },
    },
    {
      field: 'credit',
      headerName: 'Credit',
      width: 120,
      valueGetter: (value: number | undefined) => {
        return value ? `₹${value.toFixed(2)}` : '₹0.00';
      },
    },
    {
      field: 'balance',
      headerName: 'Balance',
      width: 120,
      valueGetter: (value: number | undefined) => {
        return value ? `₹${value.toFixed(2)}` : '₹0.00';
      },
    },
  ];

  const monthName = new Date(selectedYear, selectedMonth - 1).toLocaleString('en-US', {
    month: 'long',
  });

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', minHeight: '100vh', bgcolor: '#fafafa' }}>
      <AppBar position="static" sx={{ bgcolor: '#1976d2' }}>
        <Toolbar>
          <Typography variant="h6" component="div" sx={{ flexGrow: 1 }}>
            Expense Manager
          </Typography>
        </Toolbar>
      </AppBar>

      <Container maxWidth="lg" sx={{ py: 4, flex: 1 }}>
        {/* Upload Section */}
        <Paper sx={{ p: 3, mb: 4, borderRadius: 2 }}>
          <Typography variant="h5" component="h2" sx={{ mb: 3, fontWeight: 600 }}>
            Upload Statement
          </Typography>
          <UploadZone onFileUpload={handleFileUpload} />
        </Paper>

        {/* Monthly Summary Section */}
        <Paper sx={{ p: 3, mb: 4, borderRadius: 2 }}>
          <Typography variant="h5" component="h2" sx={{ mb: 3, fontWeight: 600 }}>
            Monthly Summary
          </Typography>

          {/* Filters */}
          <Box sx={{ display: 'flex', gap: 3, mb: 3, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <FormControl sx={{ minWidth: 150 }}>
              <InputLabel id="year-select-label">Year</InputLabel>
              <Select
                labelId="year-select-label"
                id="year-select"
                name="year"
                value={selectedYear}
                onChange={handleYearChange}
                label="Year"
              >
                {[...Array(6)].map((_, i) => {
                  const year = new Date().getFullYear() - 5 + i;
                  return (
                    <MenuItem key={year} value={year}>
                      {year}
                    </MenuItem>
                  );
                })}
              </Select>
            </FormControl>

            <FormControl sx={{ minWidth: 150 }}>
              <InputLabel id="month-select-label">Month</InputLabel>
              <Select
                labelId="month-select-label"
                id="month-select"
                name="month"
                value={selectedMonth}
                onChange={handleMonthChange}
                label="Month"
              >
                {[...Array(12)].map((_, i) => {
                  const monthNum = i + 1;
                  const name = new Date(0, i).toLocaleString('en-US', { month: 'long' });
                  return (
                    <MenuItem key={monthNum} value={monthNum}>
                      {name}
                    </MenuItem>
                  );
                })}
              </Select>
            </FormControl>
          </Box>

          {/* Summary Cards */}
          {Object.keys(monthlySummary).length > 0 ? (
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2 }}>
              <Card sx={{ textAlign: 'center' }}>
                <CardContent>
                  <Typography color="textSecondary" gutterBottom>
                    Total Debit
                  </Typography>
                  <Typography variant="h6" sx={{ color: '#d32f2f', fontWeight: 600 }}>
                    ₹{monthlySummary.totalDebit?.toFixed(2)}
                  </Typography>
                </CardContent>
              </Card>
              <Card sx={{ textAlign: 'center' }}>
                <CardContent>
                  <Typography color="textSecondary" gutterBottom>
                    Total Credit
                  </Typography>
                  <Typography variant="h6" sx={{ color: '#2e7d32', fontWeight: 600 }}>
                    ₹{monthlySummary.totalCredit?.toFixed(2)}
                  </Typography>
                </CardContent>
              </Card>
            </Box>
          ) : (
            <Typography color="textSecondary">
              No summary data available for the selected month.
            </Typography>
          )}
        </Paper>

        {/* Transactions Section with DataGrid */}
        <Paper sx={{ p: 3, borderRadius: 2 }}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
            <Typography variant="h5" component="h2" sx={{ fontWeight: 600 }}>
              Transactions for {monthName} {selectedYear}
            </Typography>
            <Button
              color="error"
              variant="outlined"
              startIcon={<DeleteIcon />}
              onClick={handleOpenDeleteDialog}
              disabled={transactions.length === 0}
            >
              Delete Month
            </Button>
          </Box>

          {transactions.length > 0 ? (
            <Box sx={{ height: 400, width: '100%' }}>
              <DataGrid
                rows={transactions}
                columns={columns}
                pageSizeOptions={[5, 10, 25]}
                initialState={{
                  pagination: { paginationModel: { pageSize: 10 } },
                }}
              />
            </Box>
          ) : (
            <Typography color="textSecondary">
              No transactions to display for the selected month. Upload a statement or select a
              different month.
            </Typography>
          )}

          {/* Delete Confirmation Dialog */}
          <Dialog
            open={openDeleteDialog}
            onClose={handleCloseDeleteDialog}
            aria-labelledby="alert-dialog-title"
            aria-describedby="alert-dialog-description"
          >
            <DialogTitle id="alert-dialog-title">Delete All Transactions?</DialogTitle>
            <DialogContent>
              <DialogContentText id="alert-dialog-description">
                Are you sure you want to delete all transactions for {monthName} {selectedYear}? This action cannot be undone.
              </DialogContentText>
            </DialogContent>
            <DialogActions>
              <Button onClick={handleCloseDeleteDialog} disabled={isDeleting}>
                Cancel
              </Button>
              <Button
                onClick={handleDeleteMonthTransactions}
                color="error"
                variant="contained"
                disabled={isDeleting}
              >
                {isDeleting ? 'Deleting...' : 'Delete'}
              </Button>
            </DialogActions>
          </Dialog>
        </Paper>

        {/* Snackbar for feedback */}
        <Snackbar
          open={snackbar.open}
          autoHideDuration={6000}
          onClose={handleCloseSnackbar}
          anchorOrigin={{ vertical: 'bottom', horizontal: 'left' }}
        >
          <Alert onClose={handleCloseSnackbar} severity={snackbar.severity} sx={{ width: '100%' }}>
            {snackbar.message}
          </Alert>
        </Snackbar>
      </Container>
    </Box>
  );
}

export default App;
