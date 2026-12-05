(module
  (type $void (func))
  (type $takes_i32 (func (param i32)))
  (type $bytes (array i8))

  (memory 1)
  (table 1 funcref)
  (elem (i32.const 0) $needs_i32)
  (data $three "abc")

  (func $needs_i32 (type $takes_i32))

  (func (export "unreachable")
    unreachable)

  (func (export "i32.div_s by zero") (result i32)
    i32.const 1
    i32.const 0
    i32.div_s)

  (func (export "i32.load out of bounds") (result i32)
    i32.const 65536
    i32.load)

  (func (export "call_indirect type mismatch")
    i32.const 0
    call_indirect (type $void))

  (func $recurse (export "unbounded recursion")
    call $recurse)

  (func (export "array.new_data out of bounds")
    i32.const 0
    i32.const 100
    array.new_data $bytes $three
    drop)

  (func (export "ref.as_non_null on null")
    ref.null func
    ref.as_non_null
    drop)

  (func (export "call_ref on null")
    ref.null $void
    call_ref $void)
)
