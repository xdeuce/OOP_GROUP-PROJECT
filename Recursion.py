def nthTerm(n):
    if n == 0:
        return 1
    elif n == 1:
        return 2
    elif n == 2:
        return 3
    else:
        return nthTerm(n - 1) + nthTerm(n - 2) + nthTerm(n - 3)




def factorial(n):
    if n == 0:
        return 1
    else:
       return n * factorial(n-1)

       

list = [10,3,4,5,7,6,45]

def maximum(list):
    n = len(list) - 1

    if n == 0:
        return list[n]
    else:
        return max(maximum(list[:n]), list[n])

print(maximum(list))