import React from 'react';
import { BarChart, Bar, PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';
import { Paper, Typography, Box, Grid } from '@mui/material';

interface CategorySummary {
  categoryName: string;
  totalDebit: number;
  totalCredit: number;
  transactionCount: number;
}

interface CategoryChartsProps {
  data: CategorySummary[];
}

const COLORS = ['#FF6B6B', '#4ECDC4', '#45B7D1', '#FFA07A', '#98D8C8', '#F7DC6F', '#BB8FCE', '#85C1E2'];

const CategoryCharts: React.FC<CategoryChartsProps> = ({ data }) => {
  if (!data || data.length === 0) {
    return (
      <Paper sx={{ p: 3, m: 2 }}>
        <Typography variant="body1" color="textSecondary">
          No category data available for the selected month.
        </Typography>
      </Paper>
    );
  }

  // Filter out uncategorized entries
  const categorizedData = data.filter(item => item.categoryName !== 'Uncategorized');

  // Check if any categorized data remains after filtering
  if (categorizedData.length === 0) {
    return (
      <Paper sx={{ p: 3, m: 2 }}>
        <Typography variant="body1" color="textSecondary">
          No category data available for the selected month.
        </Typography>
      </Paper>
    );
  }

  // Transform data for bar chart (showing debit and credit by category)
  const barChartData = categorizedData.map((item) => ({
    category: item.categoryName,
    Debit: parseFloat((item.totalDebit as any).toString()),
    Credit: parseFloat((item.totalCredit as any).toString()),
  }));

  // Transform data for pie chart (showing total spending by category)
  const pieChartData = categorizedData.map((item) => ({
    name: item.categoryName,
    value: parseFloat((item.totalDebit as any).toString()),
  }));

  return (
    <Box sx={{ mt: 4 }}>
      <Typography variant="h6" sx={{ mb: 3, fontWeight: 'bold' }}>
        Category-wise Analytics
      </Typography>
      
      <Box sx={{ display: 'flex', gap: 3 }}>
        {/* Bar Chart */}
        <Box sx={{ flex: '0 0 60%' }}>
          <Paper sx={{ p: 2 }}>
            <Typography variant="subtitle2" sx={{ mb: 2, fontWeight: 'bold' }}>
              Debit vs Credit by Category
            </Typography>
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={barChartData} margin={{ top: 20, right: 30, left: 0, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="category" angle={-45} textAnchor="end" height={80} />
                <YAxis />
                <Tooltip formatter={(value: any) => `₹${value.toFixed(2)}`} />
                <Legend />
                <Bar dataKey="Debit" fill="#d32f2f" />
                <Bar dataKey="Credit" fill="#2e7d32" />
              </BarChart>
            </ResponsiveContainer>
          </Paper>
        </Box>

        {/* Pie Chart */}
        <Box sx={{ flex: '0 0 40%' }}>
          <Paper sx={{ p: 2 }}>
            <Typography variant="subtitle2" sx={{ mb: 2, fontWeight: 'bold' }}>
              Spending Distribution by Category
            </Typography>
            <ResponsiveContainer width="100%" height={300}>
              <PieChart>
                <Pie
                  data={pieChartData}
                  cx="50%"
                  cy="50%"
                  labelLine={false}
                  label={({ name, value }) => `${name}: ₹${value.toFixed(2)}`}
                  outerRadius={80}
                  fill="#8884d8"
                  dataKey="value"
                >
                  {pieChartData.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={(value: any) => `₹${value.toFixed(2)}`} />
              </PieChart>
            </ResponsiveContainer>
          </Paper>
        </Box>
      </Box>
    </Box>
  );
};

export default CategoryCharts;
