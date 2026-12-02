FROM eclipse-temurin:21-jre

# libusb-1.0-0, libstdc++6 are required by picotool
# libpulse0, libasound2t64, libasound2-plugins help with sound support
RUN apt-get update && apt-get install -y --no-install-recommends \
        curl ca-certificates  \
        libusb-1.0-0 libstdc++6  \
        libpulse0 libasound2t64 libasound2-plugins && \
    curl -fsSL https://github.com/raspberrypi/pico-sdk-tools/releases/download/v2.3.1-0/picotool-2.3.1-x86_64-lin.tar.gz | tar -xz -C /opt && \
    rm -rf /var/lib/apt/lists/* && \
    ln -s /opt/picotool/picotool /usr/local/bin/picotool
RUN picotool help

RUN mkdir pico
WORKDIR /pico
RUN curl -LO https://github.com/Vejmon/lanesniffer/releases/latest/download/lanesniffer.uf2
WORKDIR /
EXPOSE 8080
COPY build/libs/*.jar app.jar
COPY asound.conf /etc/asound.conf

ENTRYPOINT ["java", "-jar", "app.jar"]