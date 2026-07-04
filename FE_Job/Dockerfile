# Sử dụng Node.js bản nhẹ
FROM node:20-alpine

# Set thư mục làm việc trong container
WORKDIR /app

# Copy package.json và package-lock.json (nếu có)
COPY package*.json ./

# Cài đặt dependencies
RUN npm install

# Copy toàn bộ source code
COPY . .

# Expose port mặc định của Vite
EXPOSE 5173

# Chạy project. Lưu ý cờ --host để expose ra ngoài container
CMD ["npm", "run", "dev", "--", "--host"]