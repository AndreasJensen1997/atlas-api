# Start with Amazon Corretto 25 Alpine base image
FROM amazoncorretto:25-alpine

# Install curl on Alpine
RUN apk update && apk add --no-cache curl

# Folder for uploaded images. Mount a volume here, or the images are lost when the container is recreated:
#   -v atlas-uploads:/data/uploads
RUN mkdir -p /data/uploads
ENV UPLOAD_DIR=/data/uploads

# Copy the jar file into the image
COPY target/app.jar /app.jar

# Expose the port your app runs on
EXPOSE 7070

# Command to run your app
CMD ["java", "-jar", "/app.jar"]