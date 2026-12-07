
import os
from pyspark.sql import SparkSession
from pyspark.sql.functions import (
    count,
    sum as spark_sum,
    date_format,
    col
)


def crear_sesion_spark():
    return (
        SparkSession.builder
        .appName("Analisis-Future-Drivers")
        .getOrCreate()
    )


def leer_tabla(spark, tabla):
    host = os.getenv("DB_HOST", "fd-mysql")
    puerto = os.getenv("DB_PORT", "3306")
    base_datos = os.getenv("DB_NAME", "future_drivers")
    usuario = os.getenv("DB_USER", "spark_reader")
    password = os.getenv("DB_PASSWORD")

    if not password:
        raise RuntimeError(
            "Falta configurar la variable DB_PASSWORD."
        )

    url = (
        f"jdbc:mysql://{host}:{puerto}/{base_datos}"
        "?useSSL=false&allowPublicKeyRetrieval=true"
        "&serverTimezone=America/Lima"
    )

    return (
        spark.read
        .format("jdbc")
        .option("url", url)
        .option("dbtable", tabla)
        .option("user", usuario)
        .option("password", password)
        .option("driver", "com.mysql.cj.jdbc.Driver")
        .option("fetchsize", "500")
        .load()
    )


def analizar_matriculas(spark):
    print("\n========== ANALISIS DE MATRICULAS ==========")

    matriculas = leer_tabla(
        spark,
        """
        (
            SELECT
                id_matricula,
                monto_final,
                canal_origen,
                fecha_matricula,
                estado_matricula
            FROM matriculas
        ) AS datos_matriculas
        """
    )

    print("\nCantidad de matriculas por estado:")
    matriculas.groupBy("estado_matricula") \
        .agg(count("*").alias("cantidad")) \
        .orderBy("estado_matricula") \
        .show(truncate=False)

    print("\nCantidad de matriculas por canal:")
    matriculas.groupBy("canal_origen") \
        .agg(count("*").alias("cantidad")) \
        .orderBy("canal_origen") \
        .show(truncate=False)

    print("\nImporte total de matriculas por mes:")
    matriculas \
        .withColumn(
            "mes",
            date_format(col("fecha_matricula"), "yyyy-MM")
        ) \
        .groupBy("mes") \
        .agg(
            count("*").alias("cantidad_matriculas"),
            spark_sum("monto_final").alias("importe_total")
        ) \
        .orderBy("mes") \
        .show(truncate=False)


def analizar_pagos(spark):
    print("\n========== ANALISIS DE PAGOS ==========")

    pagos = leer_tabla(
        spark,
        """
        (
            SELECT
                id_pago,
                id_matricula,
                monto,
                metodo_pago,
                fecha_pago
            FROM pagos
        ) AS datos_pagos
        """
    )

    print("\nCantidad e importe por metodo de pago:")
    pagos.groupBy("metodo_pago") \
        .agg(
            count("*").alias("cantidad_pagos"),
            spark_sum("monto").alias("importe_total")
        ) \
        .orderBy("metodo_pago") \
        .show(truncate=False)

    print("\nImporte de pagos por mes:")
    pagos \
        .withColumn(
            "mes",
            date_format(col("fecha_pago"), "yyyy-MM")
        ) \
        .groupBy("mes") \
        .agg(
            count("*").alias("cantidad_pagos"),
            spark_sum("monto").alias("importe_total")
        ) \
        .orderBy("mes") \
        .show(truncate=False)


def analizar_clases(spark):
    print("\n========== ANALISIS DE CLASES ==========")

    clases = leer_tabla(
        spark,
        """
        (
            SELECT
                id_clase,
                id_matricula,
                tipo_clase,
                estado
            FROM clases
        ) AS datos_clases
        """
    )

    print("\nCantidad de clases por tipo:")
    clases.groupBy("tipo_clase") \
        .agg(count("*").alias("cantidad")) \
        .orderBy("tipo_clase") \
        .show(truncate=False)

    print("\nCantidad de clases por estado:")
    clases.groupBy("estado") \
        .agg(count("*").alias("cantidad")) \
        .orderBy("estado") \
        .show(truncate=False)


def main():
    spark = crear_sesion_spark()

    spark.sparkContext.setLogLevel("WARN")

    try:
        print("==========================================")
        print(" FUTURE DRIVERS CLOUD")
        print(" Procesamiento distribuido con Apache Spark")
        print("==========================================")

        analizar_matriculas(spark)
        analizar_pagos(spark)
        analizar_clases(spark)

        print("\nAnalisis finalizado correctamente.")

    except Exception as error:
        print("\nERROR DURANTE EL ANALISIS:")
        print(str(error))
        raise

    finally:
        spark.stop()


if __name__ == "__main__":
    main()
