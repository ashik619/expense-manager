import React, { useState, useCallback } from 'react';
import { useDropzone } from 'react-dropzone';

const UploadZone = ({ onFileUpload })=> {
  const [fileName, setFileName] = useState('');
  const [uploadStatus, setUploadStatus] = useState('');

  const onDrop = useCallback(acceptedFiles => {
    // Reset state for new upload
    setFileName('');
    setUploadStatus('');

    if (acceptedFiles.length === 0) {
      setUploadStatus('Please drop an Excel (.xlsx) file.');
      return;
    }

    const file = acceptedFiles[0];

    // Basic file type validation
    if (file.type !== 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' && !file.name.endsWith('.xlsx')) {
      setUploadStatus('Invalid file type. Please upload an .xlsx file.');
      return;
    }

    setFileName(file.name);
    setUploadStatus('Processing...');

    // Simulate file upload and processing
    const formData = new FormData();
    formData.append('file', file);

    // Ideally, this would be an API call to your backend
    // For now, we'll simulate success after a short delay
    setTimeout(() => {
      setUploadStatus('Upload successful!');
      if (onFileUpload) {
        onFileUpload(file);
      }
    }, 1500);

  }, [onFileUpload]);

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: { 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet': ['.xlsx'] },
    maxFiles: 1,
  });

  return (
    <div
      {...getRootProps()}
      style={{
        border: '2px dashed #007bff',
        borderRadius: '5px',
        padding: '20px',
        textAlign: 'center',
        cursor: 'pointer',
        backgroundColor: isDragActive ? '#e9f5ff' : '#ffffff',
        margin: '20px 0',
      }}
    >
      <input {...getInputProps()} />
      {isDragActive ? (
        <p>Drop the files here ...</p>
      ) : (
        <p>Drag 'n' drop an Excel (.xlsx) file here, or click to select file</p>
      )}
      {fileName && <p>Selected file: {fileName}</p>}
      {uploadStatus && <p style={{ color: uploadStatus.includes('successful') ? 'green' : 'red' }}>{uploadStatus}</p>}
    </div>
  );
};

export default UploadZone;
