(module
  (func $down (export "down") (param $n i32) (result i32)
    (local $seen i32)
    (if (local.get $seen) (then (return (i32.const -1))))
    (local.set $seen (i32.const 1))
    (if (i32.eqz (local.get $n)) (then (return (i32.const 0))))
    (return_call $down (i32.sub (local.get $n) (i32.const 1)))))
