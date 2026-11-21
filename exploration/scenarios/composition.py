"""
Scenario documents for `allOf`, `oneOf` and `anyOf`: one small OpenAPI document per scenario, in the layout the
corpus census reads, so that each is generated and compiled like a corpus document.

    python3 exploration/scenarios/composition.py exploration/build/review-compose
    ./gradlew -q :exploration:run --args="--jobs 8 --timeout 120 --output exploration/build/review-compose"

Each document has `GET /thing` returning `Root` and `POST /thing` sending it, so the schema is read and written.
The findings of the review of 2026-11-21 are in `issues/review-allof-oneof-anyof-2026-11-21.md`.
"""
import json,hashlib,os,sys
out=sys.argv[1]
def R(n): return {"$ref":"#/components/schemas/"+n}
def O(props,req=None,**kw):
    d={"type":"object","properties":props}
    if req: d["required"]=req
    d.update(kw); return d
S={"type":"string"}; I={"type":"integer"}; N={"type":"number"}; B={"type":"boolean"}
A=O({"a":S},["a"]); Bb=O({"b":I},["b"])
Cat=O({"kind":{"type":"string","enum":["cat"]},"meows":B},["kind"]); Dog=O({"kind":{"type":"string","enum":["dog"]},"barks":B},["kind"])
sc={}
def add(name,root,ver="3.1.0",params=None,body_ct="application/json",**schemas):
    sc[name]=(root,schemas,ver,params,body_ct)
# ---- allOf
add("a01-two-refs",{"allOf":[R("A"),R("B")]},A=A,B=Bb)
add("a02-ref-plus-inline",{"allOf":[R("A"),O({"c":B})]},A=A)
add("a03-ref-plus-siblings",{"allOf":[R("A")],"properties":{"c":B},"required":["c"]},A=A)
add("a04-alias",{"allOf":[R("A")],"description":"alias"},A=A)
add("a05-conflicting-types",{"allOf":[O({"x":S}),O({"x":I})]})
add("a06-refine",{"allOf":[O({"x":S,"n":I}),O({"x":{"enum":["a","b"]},"n":{"minimum":1}})]})
add("a07-closed-member",{"allOf":[O({"a":S},additionalProperties=False),O({"b":I})]})
add("a08-nested",{"allOf":[{"allOf":[R("A"),R("B")]},O({"c":B})]},A=A,B=Bb)
add("a09-ref-union-member",{"allOf":[R("U"),O({"extra":S})]},U={"oneOf":[R("A"),R("B")]},A=A,B=Bb)
add("a10-inline-union-member",{"allOf":[O({"extra":S}),{"oneOf":[R("A"),R("B")]}]},A=A,B=Bb)
add("a11-two-union-members",{"allOf":[{"oneOf":[R("A"),R("B")]},{"oneOf":[O({"c":S},["c"]),O({"d":S},["d"])]}]},A=A,B=Bb)
add("a12-primitive",{"allOf":[S,{"minLength":1}]})
add("a13-enum-intersect",{"allOf":[{"type":"string","enum":["a","b"]},{"enum":["b","c"]}]})
add("a14-array",{"allOf":[{"type":"array","items":S},{"minItems":1}]})
add("a15-null-member",{"allOf":[R("A"),{"type":"null"}]},A=A)
add("a15b-nullable30",{"allOf":[R("A")],"nullable":True},ver="3.0.3",A=A)
add("a16-recursive",{"allOf":[R("A"),O({"children":{"type":"array","items":R("Root")}})]},A=A)
add("a17-inheritance",R("Pet"),Pet=O({"petType":S,"name":S},["petType"],discriminator={"propertyName":"petType"}),
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("a18-required-only-member",{"allOf":[R("Opt"),{"required":["a"]}]},Opt=O({"a":S,"b":I}))
add("a19-property-allof",O({"p":{"allOf":[R("A")],"description":"d","nullable":True},"q":{"allOf":[R("A"),R("B")]}}),ver="3.0.3",A=A,B=Bb)
add("a20-constraint-anyof-member",{"allOf":[R("Opt"),{"anyOf":[{"required":["a"]},{"required":["b"]}]}]},Opt=O({"a":S,"b":I}))
add("a21-map-plus-props",{"allOf":[R("M"),O({"id":S},["id"])]},M={"type":"object","additionalProperties":I})
add("a22-same-prop-two-refs",{"allOf":[O({"x":R("A")}),O({"x":R("B")})]},A=A,B=Bb)
add("a23-not-member",{"allOf":[R("A"),{"not":{"required":["z"]}}]},A=A)
add("a24-empty",{"allOf":[]})
add("a25-true-member",{"allOf":[R("A"),{}]},A=A)
add("a26-allof-string-and-object",{"allOf":[S,R("A")]},A=A)
add("a27-allof-in-items",{"type":"array","items":{"allOf":[R("A"),R("B")]}},A=A,B=Bb)
add("a28-discriminated-child-direct",R("Cat"),Pet=O({"petType":S,"name":S},["petType"],discriminator={"propertyName":"petType"}),
    Cat={"allOf":[R("Pet"),O({"meows":B})]})
# ---- unions
for kw in ("oneOf","anyOf"):
    p=kw[0:3]
    add(f"u01-{p}-primitives",{kw:[S,I,B]})
    add(f"u04-{p}-objects-keys",{kw:[R("A"),R("B")]},A=A,B=Bb)
    add(f"u05-{p}-discriminator-mapping",{kw:[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind","mapping":{"cat":"#/components/schemas/Cat","dog":"#/components/schemas/Dog"}}},Cat=Cat,Dog=Dog)
    add(f"u17-{p}-overlapping-optional",{kw:[O({"a":S}),O({"b":I})]})
    add(f"u17b-{p}-overlapping-refs",{kw:[R("OA"),R("OB")]},OA=O({"a":S,"shared":S}),OB=O({"b":I,"shared":S}))
add("u02-open-enum",{"anyOf":[S,{"type":"string","enum":["a","b"]}]})
add("u03-const-cases",{"oneOf":[{"const":"a"},{"const":"b"},{"const":1}]})
add("u03b-const-objects",{"oneOf":[O({"t":{"const":"x"},"v":S},["t"]),O({"t":{"const":"y"},"w":I},["t"])]})
add("u06-discriminator-no-mapping",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind"}},Cat=Cat,Dog=Dog)
add("u06b-discriminator-no-enum",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind"}},Cat=O({"kind":S,"meows":B},["kind"]),Dog=O({"kind":S,"barks":B},["kind"]))
add("u07-discriminator-inline",{"oneOf":[Cat,Dog],"discriminator":{"propertyName":"kind"}})
add("u08-mapping-outside",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind","mapping":{"cat":"#/components/schemas/Cat","dog":"#/components/schemas/Dog","bird":"#/components/schemas/Bird"}}},Cat=Cat,Dog=Dog,Bird=O({"kind":S,"sings":B},["kind"]))
add("u08b-mapping-two-tags",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind","mapping":{"cat":"#/components/schemas/Cat","kitten":"#/components/schemas/Cat","dog":"#/components/schemas/Dog"}}},Cat=O({"kind":S,"meows":B},["kind"]),Dog=O({"kind":S,"barks":B},["kind"]))
add("u10-nested-discriminated",{"oneOf":[R("Pets"),R("Shapes")]},
    Pets={"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind"}},Cat=Cat,Dog=Dog,
    Shapes={"oneOf":[R("Circle"),R("Square")],"discriminator":{"propertyName":"shape"}},
    Circle=O({"shape":{"type":"string","enum":["circle"]},"r":N},["shape"]),Square=O({"shape":{"type":"string","enum":["square"]},"s":N},["shape"]))
add("u11-nested-inline",{"oneOf":[S,{"oneOf":[I,B]}]})
add("u12-null-case",{"oneOf":[R("A"),{"type":"null"}]},A=A)
add("u12b-nullable30",{"oneOf":[R("A"),R("B")],"nullable":True},ver="3.0.3",A=A,B=Bb)
add("u12c-null-in-anyof-three",{"anyOf":[S,I,{"type":"null"}]})
add("u13-single",{"oneOf":[R("A")]},A=A)
add("u14-duplicate-refs",{"oneOf":[R("A"),R("A"),R("B")]},A=A,B=Bb)
add("u15-empty",{"oneOf":[]})
add("u16-one-or-many",{"oneOf":[R("A"),{"type":"array","items":R("A")}]},A=A)
add("u18-constraint-anyof",{"type":"object","properties":{"a":S,"b":I},"anyOf":[{"required":["a"]},{"required":["b"]}]})
add("u18b-constraint-oneof-no-props",{"type":"object","oneOf":[{"required":["a"]},{"required":["b"]}]})
add("u19-type-sibling",{"type":"object","oneOf":[R("A"),R("B")]},A=A,B=Bb)
add("u19b-type-string-sibling",{"type":"string","oneOf":[{"format":"date"},{"format":"date-time"}]})
add("u19c-type-string-enum-branches",{"type":"string","anyOf":[{"enum":["a","b"]},{"pattern":"^x-"}]})
add("u20-annot-siblings",{"oneOf":[S,I],"description":"d","default":"x","example":1})
add("u20b-default-int",{"oneOf":[S,I],"default":5})
add("u21-ap-sibling",{"oneOf":[R("A"),R("B")],"additionalProperties":False},A=A,B=Bb)
add("u22-case-inline-allof",{"oneOf":[{"allOf":[R("A"),O({"x":S},["x"])]},{"allOf":[R("A"),O({"y":S},["y"])]}]},A=A)
add("u23-formats",{"oneOf":[{"type":"string","format":"date-time"},{"type":"string","format":"date"},{"type":"string","format":"uuid"},S]})
add("u24-numbers",{"oneOf":[{"type":"integer","format":"int32"},{"type":"integer","format":"int64"},N]})
add("u25-object-or-map",{"oneOf":[R("A"),{"type":"object","additionalProperties":I}]},A=A)
add("u26-free-form-case",{"oneOf":[R("A"),{}]},A=A)
add("u26b-free-object-case",{"anyOf":[R("A"),{"type":"object"}]},A=A)
add("u27-boolean-schema-case",{"oneOf":[R("A"),True]},A=A)
add("u28-type-array",{"type":["string","integer"]})
add("u28b-type-array-object-array",{"type":["object","array"],"properties":{"a":S},"items":S})
add("u28c-type-array-null",{"type":["string","null"],"enum":["a","b",None]})
add("u29-recursive",{"oneOf":[S,O({"and":{"type":"array","items":R("Root")}},["and"]),O({"not":R("Root")},["not"])]})
add("u31-overlapping-enums",{"oneOf":[{"type":"string","enum":["a","b"]},{"type":"string","enum":["b","c"]}]})
add("u32-union-sites",O({"items":{"type":"array","items":{"oneOf":[S,I]}},"map":{"type":"object","additionalProperties":{"oneOf":[S,R("A")]}},"opt":{"oneOf":[S,I,{"type":"null"}]},"req":{"anyOf":[R("A"),R("B")]}},["req"]),A=A,B=Bb)
add("u33-if-then-else",{"type":"object","properties":{"k":S,"v":S},"if":{"properties":{"k":{"const":"x"}}},"then":{"required":["v"]},"else":{"required":["k"]}})
add("u34-not",{"not":{"type":"string"}})
add("u35-base-oneof-children-allof-base",R("Pet"),
    Pet={"type":"object","required":["petType"],"properties":{"petType":S,"name":S},"discriminator":{"propertyName":"petType","mapping":{"cat":"#/components/schemas/Cat","dog":"#/components/schemas/Dog"}},"oneOf":[R("Cat"),R("Dog")]},
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("u35b-wrapper-oneof-children-allof-base",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"petType","mapping":{"cat":"#/components/schemas/Cat","dog":"#/components/schemas/Dog"}}},
    Pet=O({"petType":S,"name":S},["petType"]),
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("u35c-wrapper-children-of-discriminated-base",{"oneOf":[R("Cat"),R("Dog")]},
    Pet=O({"petType":S,"name":S},["petType"],discriminator={"propertyName":"petType"}),
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("u36-case-extends-case",{"anyOf":[R("A"),R("AX")]},A=A,AX={"allOf":[R("A"),O({"x":S},["x"])]})
add("u37-inferred-tag",{"oneOf":[O({"t":{"type":"string","enum":["x"]},"v":S},["t"]),O({"t":{"type":"string","enum":["y"]},"w":I},["t"])]})
add("u37b-inferred-int-tag",{"oneOf":[R("V1"),R("V2")]},V1=O({"version":{"type":"integer","enum":[1]},"a":S},["version"]),V2=O({"version":{"type":"integer","enum":[2]},"b":S},["version"]))
add("u37c-bool-tag",{"oneOf":[R("Ok"),R("Err")]},Ok=O({"success":{"type":"boolean","enum":[True]},"data":S},["success"]),Err=O({"success":{"type":"boolean","enum":[False]},"error":S},["success"]))
add("u40-readonly-writeonly",{"oneOf":[R("RA"),R("RB")]},RA=O({"id":{"type":"string","readOnly":True},"a":S},["a"]),RB=O({"secret":{"type":"string","writeOnly":True},"b":S},["b"]))
add("u41-oneof-arrays-of-unions",{"oneOf":[{"type":"array","items":{"oneOf":[S,I]}},{"type":"array","items":R("A")}]},A=A)
add("u42-union-of-union-refs-same-case",{"oneOf":[R("U1"),R("U2")]},U1={"oneOf":[S,R("A")]},U2={"oneOf":[I,R("A")]},A=A)
add("u43-anyof-string-formats-binary",{"anyOf":[{"type":"string","format":"binary"},S]})
add("u44-oneof-props-in-cases-same-name-diff-type",{"oneOf":[O({"v":S},["v"]),O({"v":I},["v"]),O({"v":{"type":"array","items":S}},["v"])]})
add("u45-discriminator-on-nested-property-missing-in-case",{"oneOf":[R("Cat"),R("NoTag")],"discriminator":{"propertyName":"kind"}},Cat=Cat,NoTag=O({"x":S}))
add("u46-anyof-all-three-kinds",{"anyOf":[R("A"),{"type":"array","items":R("A")},S,{"type":"null"}]},A=A)
add("u47-oneof-enum-and-object",{"oneOf":[{"type":"string","enum":["auto","none"]},O({"name":S},["name"])]})
add("u48-oneof-with-title-cases",{"oneOf":[O({"a":S},["a"],title="First Thing"),O({"b":S},["b"],title="second_thing")]})
add("u49-discriminator-mapping-short-names",{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind","mapping":{"cat":"Cat","dog":"Dog"}}},Cat=Cat,Dog=Dog)
add("u50-oneof-ref-to-primitive-aliases",{"oneOf":[R("Id"),R("Count")]},Id={"type":"string","format":"uuid"},Count=I)
# ---- params / other bodies
add("p01-query-union",S,params=[{"name":"q","in":"query","schema":{"oneOf":[S,I]}},{"name":"m","in":"query","schema":{"oneOf":[S,{"type":"array","items":S}]}},{"name":"e","in":"query","schema":{"anyOf":[S,{"type":"string","enum":["a","b"]}]}}])
add("p02-header-path-union",S,params=[{"name":"h","in":"header","schema":{"oneOf":[S,I]}},{"name":"o","in":"query","schema":{"oneOf":[R("A"),S]}},{"name":"al","in":"query","schema":{"allOf":[R("E")]}}],A=A,E={"type":"string","enum":["x","y"]})
add("p03-form-body-union",O({"f":{"oneOf":[S,I]},"g":{"allOf":[R("E")]}}),body_ct="application/x-www-form-urlencoded",E={"type":"string","enum":["x","y"]})
add("p04-multipart-union",O({"f":{"oneOf":[S,I]},"file":{"oneOf":[{"type":"string","format":"binary"},{"type":"array","items":{"type":"string","format":"binary"}}]},"meta":{"allOf":[R("A")]}}),body_ct="multipart/form-data",A=A)
add("p05-form-body-is-union",{"oneOf":[R("A"),R("B")]},body_ct="application/x-www-form-urlencoded",A=A,B=Bb)
add("p06-form-body-is-allof",{"allOf":[R("A"),R("B")]},body_ct="application/x-www-form-urlencoded",A=A,B=Bb)

# ---- second batch: what the first one raised
add("b01-allof-ref-to-allof",{"allOf":[R("AB"),O({"c":B})]},AB={"allOf":[R("A"),R("B")]},A=A,B=Bb)
add("b01b-allof-ref-to-allof-inline-required",{"allOf":[R("AB"),O({"c":B})]},AB={"allOf":[R("A"),O({"b":I},["b"])]},A=A)
add("b01c-three-levels",{"allOf":[R("L2")]},L2={"allOf":[R("L1"),O({"y":S},["y"])]},L1={"allOf":[R("A"),O({"x":S},["x"])]},A=A)
add("b01d-property-of-nested",O({"p":R("L2")}),L2={"allOf":[R("L1"),O({"y":S},["y"])]},L1={"allOf":[R("A"),O({"x":S},["x"])]},A=A)
add("b02-base-no-mapping-property",O({"pet":R("Pet")}),Pet=O({"petType":S,"name":S},["petType"],discriminator={"propertyName":"petType"}),
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("b02b-base-with-mapping-property",O({"pet":R("Pet")}),Pet=O({"petType":S,"name":S},["petType"],discriminator={"propertyName":"petType","mapping":{"cat":"#/components/schemas/Cat","dog":"#/components/schemas/Dog"}}),
    Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
add("b04-nullable-union-property",O({"u":{"oneOf":[R("A"),{"type":"null"}]},"v":{"oneOf":[R("A"),R("B"),{"type":"null"}]},"w":{"anyOf":[R("A"),{"type":"null"}]}},["u","v"]),A=A,B=Bb)
add("b06-constraint-oneof-member",{"allOf":[R("Opt"),{"oneOf":[{"required":["a"]},{"required":["b"]}]}]},Opt=O({"a":S,"b":I}))
add("b08-case-also-standalone",O({"pet":{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"kind"}},"favourite":R("Cat")}),Cat=Cat,Dog=Dog)
add("b10-type-string-typeless-branches",{"type":"string","oneOf":[{"enum":["a","b"]},{"format":"uuid"}]})
add("b10b-type-object-typeless-branches",{"type":"object","oneOf":[{"properties":{"a":S},"required":["a"]},{"properties":{"b":S},"required":["b"]}]})
add("b10c-type-integer-branches",{"type":"integer","oneOf":[{"minimum":0,"maximum":10},{"enum":[99]}]})
add("b12-nullable-allof-property",O({"p":{"allOf":[R("A")],"nullable":True},"q":{"allOf":[R("A"),{"type":"null"}]}},["p","q"]),ver="3.0.3",A=A)
add("b13-anyof-ref-and-inline-extension",{"anyOf":[R("A"),O({"extra":S})]},A=A)
add("b14-oneof-in-allof-property-override",{"allOf":[R("Base"),O({"data":{"oneOf":[R("A"),R("B")]}})]},Base=O({"id":S,"data":{"type":"object"}},["id"]),A=A,B=Bb)
add("b15-discriminator-allof-children-inline-oneof",O({"pet":{"oneOf":[R("Cat"),R("Dog")],"discriminator":{"propertyName":"petType"}}}),
    Pet=O({"petType":S,"name":S},["petType","name"]),Cat={"allOf":[R("Pet"),O({"meows":B})]},Dog={"allOf":[R("Pet"),O({"barks":B})]})
index={}
os.makedirs(out+"/specs",exist_ok=True)
for name,(root,schemas,ver,params,ct) in sc.items():
    comps=dict(schemas); comps["Root"]=root
    op_get={"operationId":"getThing","responses":{"200":{"description":"ok","content":{"application/json":{"schema":R("Root")}}}}}
    if params: op_get["parameters"]=params
    op_post={"operationId":"postThing","requestBody":{"required":True,"content":{ct:{"schema":R("Root")}}},"responses":{"204":{"description":"ok"}}}
    doc={"openapi":ver,"info":{"title":"Api","version":"1"},"paths":{"/thing":{"get":op_get,"post":op_post}},"components":{"schemas":comps}}
    api="review:"+name; version="1"
    key=hashlib.sha256((api+"\0"+version).encode()).hexdigest()[:20]
    json.dump(doc,open(f"{out}/specs/{key}.json","w"),indent=1)
    index[api]={"preferred":version,"versions":{version:{"openapiVer":ver,"swaggerUrl":"https://api.apis.guru/v2/specs/review/"+name+"/openapi.json"}}}
json.dump(index,open(out+"/index.json","w"))
print(len(sc))
