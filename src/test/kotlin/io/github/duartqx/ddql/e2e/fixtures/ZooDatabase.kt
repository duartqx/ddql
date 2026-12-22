package io.github.duartqx.ddql.e2e.fixtures

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.e2e.zoo.zooConverters
import io.github.duartqx.ddql.jpa.JpaExprStrategy
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.testcontainers.containers.PostgreSQLContainer

object ZooDatabase {
  private val postgres = PostgreSQLContainer<Nothing>("postgres:19-alpine").apply { start() }

  val jdbc: NamedParameterJdbcTemplate

  init {
    val dataSource =
        PGSimpleDataSource().apply {
          setURL(postgres.jdbcUrl)
          user = postgres.username
          password = postgres.password
        }

    ResourceDatabasePopulator(
            ClassPathResource("io/github/duartqx/ddql/e2e/zoo/schema.sql"),
            ClassPathResource("io/github/duartqx/ddql/e2e/zoo/seed.sql"),
        )
        .execute(dataSource)
    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))
    jdbc = NamedParameterJdbcTemplate(dataSource)
  }
}
