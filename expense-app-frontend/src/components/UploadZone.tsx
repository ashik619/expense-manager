import React, { useState, useCallback } from 'react';
import { useDropzone } from 'react-dropzone';
import { Box, Typography, Alert, Paper } from '@mui/material';
import CloudUploadIcon from '@mui/icons-material/CloudUpload';
import { uploadFile } from '../api/api';

interface UploadZoneProps {
  onFileUpload: (file: File) => void;
}

const UploadZone: React.FC<UploadZoneProps> = ({ onFileUpload }) => {
  const [fileName, setFileName] = useState<string>('');
  const [uploadStatus, setUploadStatus] = useState<string>('');
  const [statusType, setStatusType] = useState<'success' | 'error' | 'info'>('info');

  const onDrop = useCallback(
    async (acceptedFiles: File[]) => {
      // Reset state for new upload
      setFileName('');
      setUploadStatus('');

      if (acceptedFiles.length === 0) {
        setUploadStatus('Please drop an Excel (.xlsx) file.');
        setStatusType('error');
        return;
      }

      const file = acceptedFiles[0];

      // Basic file type validation
      if (
        file.type !== 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' &&
        !file.name.endsWith('.xlsx')
      ) {
        setUploadStatus('Invalid file type. Please upload an .xlsx file.');
        setStatusType('error');
        return;
      }

      setFileName(file.name);
      setUploadStatus('Processing...');
      setStatusType('info');

      try {
        await uploadFile(file);
        setUploadStatus('Upload successful!');
        setStatusType('success');
        if (onFileUpload) {
          onFileUpload(file);
        }
      } catch (error) {
        setUploadStatus('Upload failed. Please try again.');
        setStatusType('error');
        console.error('Upload error:', error);
      }
    },
    [onFileUpload]
  );

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: { 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet': ['.xlsx'] },
    maxFiles: 1,
  });

  return (
    <Box>
      <Paper
        {...getRootProps()}
        sx={{
          border: '2px dashed',
          borderColor: isDragActive ? 'primary.main' : '#bdbdbd',
          borderRadius: 2,
          p: 4,
          textAlign: 'center',
          cursor: 'pointer',
          bgcolor: isDragActive ? '#f5f5f5' : '#fafafa',
          transition: 'all 0.3s ease',
          '&:hover': {
            borderColor: 'primary.main',
            bgcolor: '#f5f5f5',
          },
        }}
      >
        <input {...getInputProps()} />
        <CloudUploadIcon sx={{ fontSize: 48, color: 'primary.main', mb: 2 }} />
        {isDragActive ? (
          <Typography variant="h6" sx={{ color: 'primary.main', fontWeight: 600 }}>
            Drop the Excel file here...
          </Typography>
        ) : (
          <Box>
            <Typography variant="h6" sx={{ fontWeight: 600, mb: 1 }}>
              Drag & Drop Your Excel File
            </Typography>
            <Typography variant="body2" color="textSecondary">
              or click to select an Excel (.xlsx) file from your computer
            </Typography>
          </Box>
        )}
      </Paper>

      {fileName && (
        <Typography variant="body2" sx={{ mt: 2, color: 'textSecondary' }}>
          Selected file: <strong>{fileName}</strong>
        </Typography>
      )}

      {uploadStatus && (
        <Alert
          severity={statusType}
          sx={{ mt: 2 }}
          onClose={() => setUploadStatus('')}
        >
          {uploadStatus}
        </Alert>
      )}
    </Box>
  );
};

export default UploadZone;
