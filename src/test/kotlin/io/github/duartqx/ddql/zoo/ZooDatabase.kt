package io.github.duartqx.ddql.zoo

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.jpa.JpaExprStrategy
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.springframework.transaction.PlatformTransactionManager
import org.testcontainers.containers.PostgreSQLContainer

object ZooDatabase {
  private val postgres = PostgreSQLContainer<Nothing>("postgres:19-alpine").apply { start() }

  val jdbc: NamedParameterJdbcTemplate

  val transactionManager: PlatformTransactionManager

  init {
    val dataSource =
        PGSimpleDataSource().apply {
          setURL(postgres.jdbcUrl)
          user = postgres.username
          password = postgres.password
        }

    ResourceDatabasePopulator(
            ClassPathResource("io/github/duartqx/ddql/zoo/schema.sql"),
            ClassPathResource("io/github/duartqx/ddql/zoo/seed.sql"),
        )
        .execute(dataSource)
    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))
    jdbc = NamedParameterJdbcTemplate(dataSource)
    transactionManager = DataSourceTransactionManager(dataSource)
  }
}
