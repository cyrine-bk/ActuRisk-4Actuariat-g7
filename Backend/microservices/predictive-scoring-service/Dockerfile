FROM python:3.13-slim
WORKDIR /app
ENV PYTHONUNBUFFERED=1 PYTHONDONTWRITEBYTECODE=1
COPY requirements.txt constraints.txt ./
# Le cache garde les telechargements si la connexion coupe
RUN --mount=type=cache,target=/root/.cache/pip pip install --retries 10 --timeout 60 -r requirements.txt -c constraints.txt
COPY app ./app
EXPOSE 8085
# Eureka recoit l'adresse du conteneur
CMD ["sh", "-c", "export EUREKA_INSTANCE_IP=$(hostname -i | cut -d' ' -f1) && export EUREKA_INSTANCE_HOST=$EUREKA_INSTANCE_IP && exec uvicorn app.main:app --host 0.0.0.0 --port 8085"]
