# app/eureka.py - enregistre le service dans Eureka sous le nom PREDICTIVE-SCORING
import os
import socket

from py_eureka_client.eureka_client import EurekaClient

APP_NAME = "PREDICTIVE-SCORING"


def get_port() -> int:
    return int(os.getenv("PORT", "8085"))


def eureka_enabled() -> bool:
    return os.getenv("EUREKA_ENABLED", "true").lower() != "false"


def _resolve_ip(host: str) -> str:
    if host == "localhost":
        return "127.0.0.1"
    try:
        return socket.gethostbyname(host)
    except OSError:
        try:
            return socket.gethostbyname(socket.gethostname())
        except OSError:
            return "127.0.0.1"


def create_eureka_client(port: int) -> EurekaClient:
    host = os.getenv("EUREKA_INSTANCE_HOST", "localhost")
    ip = os.getenv("EUREKA_INSTANCE_IP") or _resolve_ip(host)
    base_url = f"http://{host}:{port}"
    return EurekaClient(
        eureka_server=os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka"),
        app_name=APP_NAME,
        instance_host=host,
        instance_ip=ip,
        instance_port=port,
        home_page_url=f"{base_url}/swagger-ui",
        status_page_url=f"{base_url}/info",
        health_check_url=f"{base_url}/health",
    )
