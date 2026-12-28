"""Valeurs ${VAR:defaut} des fichiers YAML de config-repo."""
import unittest
from unittest.mock import patch

from tests.test_securite import config


class ResoudreTest(unittest.TestCase):

    def test_valeurs(self):
        r = config.resoudre
        self.assertEqual("mongodb://localhost:27017", r("mongodb://localhost:27017", {}))
        self.assertEqual("http://eureka:8761/eureka/", r("${ACTURISK_TEST:http://eureka:8761/eureka/}", {}))
        self.assertEqual("b", r("${ACTURISK_TEST:${ACTURISK_TEST_2:b}}", {}))
        self.assertEqual("x-1", r("x-${cle}", {"cle": 1}))
        with patch.dict("os.environ", {"ACTURISK_TEST": "env"}):
            self.assertEqual("env", r("${ACTURISK_TEST:defaut}", {"ACTURISK_TEST": "config"}))
        with self.assertRaises(RuntimeError):
            r("${ACTURISK_TEST}", {})


if __name__ == "__main__":
    unittest.main()
