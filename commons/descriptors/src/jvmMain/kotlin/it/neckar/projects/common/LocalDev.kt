/*
 * Copyright (C) 2013-2026 Neckar IT GmbH, Mössingen, Germany
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Linking this library statically or dynamically with other modules is
 * making a combined work based on this library. Thus, the terms and
 * conditions of the GNU General Public License cover the whole combination.
 *
 * As a special exception, the copyright holders of this library give you
 * permission to link this library with independent modules, regardless of
 * the license terms of these independent modules, and to copy and distribute
 * the resulting combined work under terms of your choice, provided that every
 * copy of the combined work is accompanied by a complete copy of the source
 * code of this library.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package it.neckar.projects.common

/**
 * The domain and the addresses of every host of the local dev setup, e.g. `patterns3.local.neckar.dev` on `fd10:11:12::13` and `10.11.12.13`.
 */
object LocalDev {
  /**
   * The IPv6 Dev-IP, on `lo` as `/128`; the machine and its containers reach it, no other machine does.
   * A configuration that names one address names this one.
   */
  const val Address: String = "fd10:11:12::13"

  /**
   * The IPv4 Dev-IP for a client that picks IPv4 before a unique local IPv6 address: the JVM by default, Go and musl by RFC 6724; on `lo` as `/32`.
   */
  const val Ipv4FallbackAddress: String = "10.11.12.13"

  /** [Address] inside a URL or a compose port entry. */
  const val UrlHost: String = "[$Address]"

  /** Every address a local host answers on, [Address] first. */
  val Addresses: List<String> = listOf(Address, Ipv4FallbackAddress)

  /**
   * The domain whose every name resolves to [Addresses] through `dnsmasq`, on the machine and in every container of the local stack.
   */
  const val Domain: String = "local.neckar.dev"

  /**
   * The name `./gradlew verify` resolves to check the resolution of [Domain]; no service answers under it.
   */
  const val VerifyHost: String = "verify.$Domain"

  /**
   * The local host of [subdomain], e.g. `s3-console` for `s3-console.local.neckar.dev`.
   */
  fun host(subdomain: String): String = "$subdomain.$Domain"
}
