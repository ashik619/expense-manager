import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080'; // Replace with your actual API base URL if different from root

export const uploadFile = async (file: File) => {
  const formData = new FormData();
  formData.append('file', file);

  try {
    const response = await axios.post(`${API_BASE_URL}/api/transactions/upload`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    });
    return response.data;
  } catch (error) {
    console.error("Error uploading file:", error);
    throw error;
  }
};

export const getMonthlyTransactions = async (year: number, month: number) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/api/transactions/monthly`, {
      params: { year, month }
    });
    return response.data;
  } catch (error) {
    console.error("Error fetching monthly transactions:", error);
    throw error;
  }
};

export const getMonthlySummary = async (year: number, month: number) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/api/transactions/monthly/summary`, {
      params: { year, month }
    });
    return response.data;
  } catch (error) {
    console.error("Error fetching monthly summary:", error);
    throw error;
  }
};

export const getCategoryWiseSummary = async (year: number, month: number) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/api/transactions/monthly/category-summary`, {
      params: { year, month }
    });
    return response.data;
  } catch (error) {
    console.error("Error fetching category-wise summary:", error);
    throw error;
  }
};

export const deleteMonthTransactions = async (year: number, month: number) => {
  try {
    const response = await axios.delete(`${API_BASE_URL}/api/transactions/month`, {
      params: { year, month }
    });
    return response.data;
  } catch (error) {
    console.error("Error deleting month transactions:", error);
    throw error;
  }
};

export const clearTransactions = async () => {
  try {
    await axios.delete(`${API_BASE_URL}/api/transactions`);
  } catch (error) {
    console.error("Error clearing transactions:", error);
    throw error;
  }
};

// Category API endpoints

export const getCategories = async () => {
  try {
    const response = await axios.get(`${API_BASE_URL}/api/categories`);
    return response.data;
  } catch (error) {
    console.error("Error fetching categories:", error);
    throw error;
  }
};

export const createCategory = async (categoryName: string, merchants: string[]) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/api/categories`, {
      categoryName,
      merchants
    });
    return response.data;
  } catch (error) {
    console.error("Error creating category:", error);
    throw error;
  }
};

export const updateCategory = async (id: number, categoryName: string, merchants: string[]) => {
  try {
    const response = await axios.put(`${API_BASE_URL}/api/categories/${id}`, {
      categoryName,
      merchants
    });
    return response.data;
  } catch (error) {
    console.error("Error updating category:", error);
    throw error;
  }
};

export const deleteCategory = async (id: number) => {
  try {
    await axios.delete(`${API_BASE_URL}/api/categories/${id}`);
  } catch (error) {
    console.error("Error deleting category:", error);
    throw error;
  }
};

export const assignCategoryToTransaction = async (transactionId: number, categoryId: number) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/api/transactions/${transactionId}/category`, {
      categoryId
    });
    return response.data;
  } catch (error) {
    console.error("Error assigning category to transaction:", error);
    throw error;
  }
};
