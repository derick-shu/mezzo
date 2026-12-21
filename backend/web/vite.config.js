import{defineConfig}from'vite';import react from'@vitejs/plugin-react';export default defineConfig({base:'/api/console/',plugins:[react()],build:{outDir:'dist',emptyOutDir:true}});
