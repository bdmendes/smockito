package com.bdmendes.smockito.internal

class MockitoAgentSpec extends munit.FunSuite:

  test("find the Mockito agent method"):
    assertEquals(MockitoAgent.method().nn.getName.nn, "premain")
