package com.vannchhai.chhaivpn.core

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vannchhai.chhaivpn.model.AppSettings
import com.vannchhai.chhaivpn.model.RoutingMode
import com.vannchhai.chhaivpn.model.ServerProfile
import com.vannchhai.chhaivpn.model.VpnProtocol

object XrayConfigGenerator {
    const val SOCKS_PORT = 10808
    const val HTTP_PORT = 10809
    private const val PLAIN_VLESS_RELAY_PORT = 10810
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun generate(profile: ServerProfile, settings: AppSettings): String {
        val needsPlainVlessRelay = profile.protocol == VpnProtocol.VLESS &&
            (profile.security.isBlank() || profile.security.equals("none", ignoreCase = true))

        val root = JsonObject()

        root.add("log", JsonObject().apply {
            addProperty("loglevel", "warning")
        })

        root.add("stats", JsonObject())
        root.add("policy", JsonObject().apply {
            add("levels", JsonObject().apply {
                add("0", JsonObject().apply {
                    addProperty("statsUserUplink", true)
                    addProperty("statsUserDownlink", true)
                })
            })
            add("system", JsonObject().apply {
                addProperty("statsOutboundUplink", true)
                addProperty("statsOutboundDownlink", true)
            })
        })

        root.add("dns", JsonObject().apply {
            add("servers", JsonArray().apply {
                add(settings.dnsServer)
                add(settings.fallbackDns)
            })
        })

        root.add("inbounds", JsonArray().apply {
            add(JsonObject().apply {
                addProperty("tag", "socks-in")
                addProperty("port", SOCKS_PORT)
                addProperty("listen", "127.0.0.1")
                addProperty("protocol", "socks")
                add("settings", JsonObject().apply {
                    addProperty("auth", "noauth")
                    addProperty("udp", true)
                })
                add("sniffing", JsonObject().apply {
                    addProperty("enabled", true)
                    add("destOverride", JsonArray().apply {
                        add("http")
                        add("tls")
                        add("quic")
                    })
                })
            })
            add(JsonObject().apply {
                addProperty("tag", "http-in")
                addProperty("port", HTTP_PORT)
                addProperty("listen", "127.0.0.1")
                addProperty("protocol", "http")
            })
            if (needsPlainVlessRelay) {
                add(JsonObject().apply {
                    addProperty("tag", "vless-plain-relay")
                    addProperty("port", PLAIN_VLESS_RELAY_PORT)
                    addProperty("listen", "127.0.0.1")
                    addProperty("protocol", "dokodemo-door")
                    add("settings", JsonObject().apply {
                        addProperty("address", profile.address)
                        addProperty("port", profile.port)
                        addProperty("network", "tcp,udp")
                    })
                })
            }
        })

        root.add("outbounds", JsonArray().apply {
            add(buildProxyOutbound(profile, needsPlainVlessRelay))
            add(JsonObject().apply {
                addProperty("tag", "direct")
                addProperty("protocol", "freedom")
            })
            add(JsonObject().apply {
                addProperty("tag", "block")
                addProperty("protocol", "blackhole")
            })
        })

        val rules = JsonArray()
        if (needsPlainVlessRelay) {
            rules.add(JsonObject().apply {
                addProperty("type", "field")
                add("inboundTag", JsonArray().apply { add("vless-plain-relay") })
                addProperty("outboundTag", "direct")
            })
        }
        if (settings.routingMode == RoutingMode.BYPASS_LAN) {
            rules.add(JsonObject().apply {
                addProperty("type", "field")
                add("ip", JsonArray().apply {
                    add("10.0.0.0/8")
                    add("172.16.0.0/12")
                    add("192.168.0.0/16")
                    add("127.0.0.0/8")
                    add("169.254.0.0/16")
                    add("::1/128")
                    add("fc00::/7")
                    add("fe80::/10")
                })
                addProperty("outboundTag", "direct")
            })
        }
        rules.add(JsonObject().apply {
            addProperty("type", "field")
            addProperty("network", "tcp,udp")
            addProperty("outboundTag", "proxy")
        })

        root.add("routing", JsonObject().apply {
            addProperty("domainStrategy", "IPIfNonMatch")
            add("rules", rules)
        })

        return gson.toJson(root)
    }

    private fun buildProxyOutbound(p: ServerProfile, useLocalRelay: Boolean): JsonObject {
        val outbound = JsonObject().apply {
            addProperty("tag", "proxy")
        }
        val targetAddress = if (useLocalRelay) "127.0.0.1" else p.address
        val targetPort = if (useLocalRelay) PLAIN_VLESS_RELAY_PORT else p.port

        when (p.protocol) {
            VpnProtocol.VLESS -> {
                outbound.addProperty("protocol", "vless")
                outbound.add("settings", JsonObject().apply {
                    add("vnext", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", targetAddress)
                            addProperty("port", targetPort)
                            add("users", JsonArray().apply {
                                add(JsonObject().apply {
                                    addProperty("id", p.uuidOrPassword)
                                    addProperty("encryption", "none")
                                    if (p.flow.isNotBlank()) addProperty("flow", p.flow)
                                    addProperty("level", 0)
                                })
                            })
                        })
                    })
                })
            }

            VpnProtocol.VMESS -> {
                outbound.addProperty("protocol", "vmess")
                outbound.add("settings", JsonObject().apply {
                    add("vnext", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", p.address)
                            addProperty("port", p.port)
                            add("users", JsonArray().apply {
                                add(JsonObject().apply {
                                    addProperty("id", p.uuidOrPassword)
                                    addProperty("alterId", 0)
                                    addProperty("security", "auto")
                                    addProperty("level", 0)
                                })
                            })
                        })
                    })
                })
            }

            VpnProtocol.TROJAN -> {
                outbound.addProperty("protocol", "trojan")
                outbound.add("settings", JsonObject().apply {
                    add("servers", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", p.address)
                            addProperty("port", p.port)
                            addProperty("password", p.uuidOrPassword)
                            addProperty("level", 0)
                        })
                    })
                })
            }

            VpnProtocol.SHADOWSOCKS -> {
                outbound.addProperty("protocol", "shadowsocks")
                outbound.add("settings", JsonObject().apply {
                    add("servers", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", p.address)
                            addProperty("port", p.port)
                            addProperty("password", p.uuidOrPassword)
                            addProperty("method", p.method)
                            addProperty("level", 0)
                        })
                    })
                })
            }
        }

        outbound.add("streamSettings", buildStreamSettings(p))
        return outbound
    }

    private fun buildStreamSettings(p: ServerProfile): JsonObject {
        return JsonObject().apply {
            addProperty("network", p.network)
            addProperty("security", p.security)

            when (p.security.lowercase()) {
                "tls" -> {
                    add("tlsSettings", JsonObject().apply {
                        if (p.sni.isNotBlank()) addProperty("serverName", p.sni)
                        if (p.fingerprint.isNotBlank()) addProperty("fingerprint", p.fingerprint)
                        if (p.alpn.isNotBlank()) {
                            add("alpn", JsonArray().apply {
                                p.alpn.split(",").forEach { add(it.trim()) }
                            })
                        }
                    })
                }
                "reality" -> {
                    add("realitySettings", JsonObject().apply {
                        if (p.sni.isNotBlank()) addProperty("serverName", p.sni)
                        addProperty("fingerprint", p.fingerprint.ifBlank { "chrome" })
                        addProperty("publicKey", p.publicKey)
                        if (p.shortId.isNotBlank()) addProperty("shortId", p.shortId)
                    })
                }
            }

            when (p.network.lowercase()) {
                "ws" -> {
                    add("wsSettings", JsonObject().apply {
                        addProperty("path", p.path.ifBlank { "/" })
                        val wsHost = p.host.ifBlank { p.sni.ifBlank { p.address } }
                        if (wsHost.isNotBlank()) {
                            add("headers", JsonObject().apply {
                                addProperty("Host", wsHost)
                            })
                        }
                    })
                }
                "grpc" -> {
                    add("grpcSettings", JsonObject().apply {
                        addProperty("serviceName", p.path.removePrefix("/"))
                    })
                }
            }
        }
    }
}
